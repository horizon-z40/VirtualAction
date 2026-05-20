# VirtualAction Local HTTP Protocol

Base URL:

```text
http://<android-ip>:8765
```

All tap requests require:

```http
Authorization: Bearer <token>
Content-Type: application/json
```

## `GET /health`

Returns service and display state.

Example response:

```json
{
  "ok": true,
  "serverPort": 8765,
  "serviceEnabled": true,
  "display": {
    "width": 1080,
    "height": 2400
  },
  "ipAddresses": ["192.168.1.42"]
}
```

## `POST /tap`

Request:

```json
{
  "x": 500,
  "y": 1200,
  "durationMs": 50
}
```

Responses:

- `200`: tap accepted and completed.
- `400`: invalid JSON, missing fields, or out-of-bounds coordinates.
- `401`: missing or invalid bearer token.
- `409`: accessibility service is not enabled or gesture dispatch failed.
- `404`: unknown route.

Coordinates are raw Android screen pixels for the current display orientation.
