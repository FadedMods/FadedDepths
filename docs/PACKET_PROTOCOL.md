# Packet protocol

Module: `FadedDepths`. Command identity comes from the actual server-side player. Primitive survey fields encode server-filtered room/node/exit lists; clients receive no complete undiscovered plan.

| Client command | Fields | Authority checks |
| --- | --- | --- |
| RequestEntrance | entranceId, x, y, z | Server substitutes actual player coordinates; catalog radius and sandbox flags |
| RequestTransition | floorId, delta | Actual floor/Z and proximity to the requested saved exit; session deduplication |
| ClientReady | sessionId, digest | Actual username must belong to the session; matching digest; completed sessions reject replay |
| Survey | none | Actual underground floor; cooldown; per-player exploration |
| StartNode | nodeId | Actual node distance/Z, life, usable primary-hand pickaxe for ore, cooldown, depletion and power prerequisites |
| CompleteNode | ticket | Player-scoped ticket, elapsed work, expiry and all location/tool checks again |
| Reconnect | none | Saved checkpoint or surface recovery |
| BeginExpedition | none | Sandbox permits repeatable expeditions; geometry and finite resources stay fixed |
| Admin | cmd, arg | Server-side admin access level |

| Server command | Main fields |
| --- | --- |
| Transition | ok, sessionId, floorId, digest, state, title, danger |
| Wait / Error | reason |
| Arrive | floorId, digest, x, y, z, title, danger, rewards |
| Recover | ok, floorId, x, y, z, saved |
| Survey | explored rooms/nodes/exits, floor bounds, air/band/flood, utility flags, exploration counts |
| SurveyClosed | reason |
| NodeWork | ok, reason, ticket, seconds |
| NodeResult | ok, reason, items, delivered |
| Expedition | ok, runId |
| Admin | ok, response |

Java performs native teleport after destination validation, commit and chunk readiness. The server remains authoritative; clients never write geometry, resources, encounters or floor state. Death-save is driven by the authority-side mixin; there is no client PlayerDeath command.

Java-originated transition chatter uses PacketBudget. Survey and work commands also have server cooldowns. Geometry replication uses vanilla object/chunk transport. Numeric bridge results normalize to Kahlua numbers.
