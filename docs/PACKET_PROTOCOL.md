# Packet protocol

Module name: `FadedDepths`. Payloads are strings/numbers/booleans only.

## Client → server

| Command | Fields | Meaning |
| --- | --- | --- |
| `RequestEntrance` | none | Start station or first dungeon floor |
| `RequestTransition` | `floorId`, `delta` | Next/previous logical floor |
| `ClientReady` | `sessionId`, `digest` | Overlay shown; digest checked |
| `Reconnect` | none | Restore last checkpoint |
| `Admin` | `cmd`, `arg` | Admin-only |

## Server → client

| Command | Fields |
| --- | --- |
| `Transition` | `ok`, `sessionId`, `floorId`, `digest`, `state` |
| `Wait` | `reason` |
| `Arrive` | `floorId`, `digest`, `x`, `y`, `z` |
| `Recover` | `floorId`, `x`, `y`, `z` |
| `Error` | `reason` |
| `Admin` | `ok`, `response` |

Teleport uses `GameServer.sendTeleport` after destination chunks are committed. Players are never moved before `destinationCommitted && destinationValidated`.

Packet budget: sandbox `FadedDepths.PacketBudget` packets per tick for Java-originated chatter. Geometry replication uses vanilla `transmitCompleteItemToClients` on the written objects, not per-zombie custom packets.
