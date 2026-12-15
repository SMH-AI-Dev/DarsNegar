import json
import httpx

class OllamaProvider:
    """Port to a local Ollama server. Never fabricates responses: if the server
    or model is unavailable, callers receive a real error/unavailable state."""

    def __init__(self, base_url: str, model: str = ""):
        self.base_url, self.model = base_url.rstrip("/"), model

    async def status(self) -> dict:
        try:
            async with httpx.AsyncClient(timeout=3.0) as client:
                response = await client.get(f"{self.base_url}/api/tags")
                response.raise_for_status()
                data = response.json()
            models = [m["name"] for m in data.get("models", []) if m.get("name")]
            configured = self.model or (self.resolve_model(models) if models else None)
            return {"state": "available", "installed_models": models,
                    "configured_model": configured,
                    "model_ready": bool(configured) and configured in models}
        except (httpx.HTTPError, ValueError):
            return {"state": "unavailable", "installed_models": [],
                    "configured_model": self.model or None,
                    "model_ready": False,
                    "detail": "Ollama is unreachable; verify that it is running and URL is correct."}

    # Preferred order when no explicit model is configured: smallest/fastest first.
    _PREFERENCE = ("4b", "7b", "8b", "14b", "20b", "32b", "33b", "35b", "36b")

    def resolve_model(self, installed: list[str]) -> str:
        if self.model:
            if self.model not in installed:
                raise RuntimeError(
                    f"Configured model '{self.model}' is not installed locally. "
                    f"Installed: {installed}")
            return self.model
        if not installed:
            raise RuntimeError("No local model installed in Ollama.")
        lowered = [m.lower() for m in installed]
        for tag in self._PREFERENCE:
            for m, lm in zip(installed, lowered):
                if tag in lm:
                    return m
        return installed[0]

    def chat_json(self, system: str, user: str, model: str,
                  timeout: float = 600.0, num_ctx: int = 4096,
                  temperature: float = 0.2) -> dict:
        """Synchronous chat call used by background workers. Returns parsed JSON.
        Raises RuntimeError with a real message on any failure."""
        payload = {
            "model": model,
            "format": "json",
            "stream": False,
            "options": {"temperature": temperature, "num_ctx": num_ctx},
            "messages": [
                {"role": "system", "content": system},
                {"role": "user", "content": user},
            ],
        }
        try:
            with httpx.Client(timeout=timeout) as client:
                response = client.post(f"{self.base_url}/api/chat", json=payload)
                if response.status_code >= 500:
                    raise RuntimeError(
                        f"Ollama server error {response.status_code} for model '{model}'. "
                        f"Body: {response.text[:300]}"
                    )
                response.raise_for_status()
                data = response.json()
        except httpx.HTTPError as exc:
            raise RuntimeError(f"Ollama chat request failed: {exc}") from exc
        content = data.get("message", {}).get("content", "")
        if not content:
            raise RuntimeError("Ollama returned an empty response.")
        return extract_json(content)


def extract_json(text: str) -> dict:
    """Extract the first JSON object from model output."""
    start = text.find("{")
    end = text.rfind("}")
    if start == -1 or end == -1 or end <= start:
        raise RuntimeError("Model output did not contain a JSON object.")
    try:
        return json.loads(text[start:end + 1])
    except json.JSONDecodeError as exc:
        raise RuntimeError(f"Model output JSON is invalid: {exc}") from exc
