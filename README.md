# GregTech Crate Sorter

A small Forge mod that adds middle-click sorting to the crates from
GregTech CEu Modern. It is deliberately limited to crate storage slots and
does not enable sorting in other LDLib or GTCEu machine inventories.

## Supported environment

- Minecraft 1.20.1
- Forge 47.4.10 or newer
- GregTech CEu Modern 7.5.1
- Arclight `1.20.1-1.0.6-SNAPSHOT-6de9fec` (Forge 47.4.18)

The mod must be installed on both the client and the server. When Inventory
Profiles Next is present, crate sorting uses its `@default` item rule so the
result matches ordinary chests. IPN remains optional; without it, the mod
falls back to vanilla creative-tab order. The existing LDLib integration
exclusion can remain unchanged.

## Usage

Open any GTCEu crate and middle-click one of the crate's storage slots. The
client determines the same item order Inventory Profiles Next uses for normal
containers. The server validates that order, consolidates compatible partial
stacks, and applies it to the crate. Middle-clicking the player inventory or
another GTCEu machine is ignored.

Sorting is rejected unless the same crate menu is still open, the carried
cursor stack is empty, the player is within eight blocks, and the block entity
at the requested position is the menu's crate.

## Building

Use Java 17:

```powershell
.\gradlew.bat build
```

The distributable jar is written to `build/libs/`.
