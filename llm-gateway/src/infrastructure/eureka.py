import asyncio
import logging
from contextlib import suppress

import httpx

from src.core.config import Settings
from src.core.constants import SERVICE_NAME


class EurekaRegistration:
    def __init__(self, client: httpx.AsyncClient, settings: Settings, logger: logging.Logger) -> None:
        self._client = client
        self._settings = settings
        self._logger = logger
        self._base_url = settings.eureka_url.rstrip("/")
        self._app_name = SERVICE_NAME.upper()
        self._host = settings.eureka_instance_host
        self._instance_id = f"{self._host}:{SERVICE_NAME}:{settings.server_port}"
        self._heartbeat_task: asyncio.Task[None] | None = None

    async def start(self) -> None:
        await self._register()
        self._heartbeat_task = asyncio.create_task(
            self._heartbeat_loop(), name="eureka-heartbeat"
        )

    async def stop(self) -> None:
        if self._heartbeat_task:
            self._heartbeat_task.cancel()
            with suppress(asyncio.CancelledError):
                await self._heartbeat_task
        try:
            await self._client.delete(
                f"{self._base_url}/apps/{self._app_name}/{self._instance_id}",
                timeout=5,
            )
        except httpx.HTTPError:
            self._logger.warning("Could not deregister from Eureka")

    async def _register(self) -> None:
        instance = {
            "instance": {
                "instanceId": self._instance_id,
                "hostName": self._host,
                "app": self._app_name,
                "ipAddr": self._host,
                "status": "UP",
                "port": {"$": self._settings.server_port, "@enabled": "true"},
                "vipAddress": SERVICE_NAME,
                "secureVipAddress": SERVICE_NAME,
                "dataCenterInfo": {
                    "@class": "com.netflix.appinfo.InstanceInfo$DefaultDataCenterInfo",
                    "name": "MyOwn",
                },
                "healthCheckUrl": f"http://{self._host}:{self._settings.server_port}/health",
                "statusPageUrl": f"http://{self._host}:{self._settings.server_port}/health",
                "homePageUrl": f"http://{self._host}:{self._settings.server_port}/",
            }
        }
        try:
            response = await self._client.post(
                f"{self._base_url}/apps/{self._app_name}", json=instance, timeout=5
            )
            response.raise_for_status()
            self._logger.info("Registered with Eureka as %s", self._instance_id)
        except httpx.HTTPError:
            self._logger.warning("Eureka is unavailable; retrying through heartbeat")

    async def _heartbeat_loop(self) -> None:
        while True:
            await asyncio.sleep(self._settings.eureka_heartbeat_interval_seconds)
            try:
                response = await self._client.put(
                    f"{self._base_url}/apps/{self._app_name}/{self._instance_id}",
                    timeout=5,
                )
                if response.status_code == 404:
                    await self._register()
                else:
                    response.raise_for_status()
            except httpx.HTTPError:
                self._logger.warning("Eureka heartbeat failed")
