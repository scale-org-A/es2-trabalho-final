from typing import Protocol


class ModelProvisioner(Protocol):
    async def ensure_model(self, model: str, *, allow_pull: bool) -> None: ...


class NoOpModelProvisioner:
    """Used for providers whose models are managed outside this service."""

    async def ensure_model(self, model: str, *, allow_pull: bool) -> None:
        return None
