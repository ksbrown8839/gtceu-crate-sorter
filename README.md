# GregTech Crate Sorter

A small Forge mod that adds middle-click sorting to the crates from
GregTech CEu Modern. It is deliberately limited to crate storage slots and
does not enable sorting in other LDLib or GTCEu machine inventories. When
Crafting Station Improved is installed, it also adds preferred adjacent
inventories, persistent routing filters, and per-player last-tab memory.

## Supported environment

- Minecraft 1.20.1
- Forge 47.4.10 or newer
- GregTech CEu Modern 7.5.1
- Arclight `1.20.1-1.0.6-SNAPSHOT-6de9fec` (Forge 47.4.18)
- Crafting Station Improved `1.20.1-1.3.2` (optional)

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

### Crafting Station preferences

When a Crafting Station has adjacent inventories:

- Left-click a tab normally to select it. That tab is remembered separately
  for each player and restored the next time they open that station.
- Right-click a tab to make that adjacent block the station's shared preferred
  inventory. Right-click it again to clear the preference.
- A small red bookmark marks the preferred tab.
- Shift-right-click a tab to open its routing filter. A small cyan square
  marks tabs with an enabled filter.

The preference follows the adjacent block position rather than the tab number,
so adding or removing another neighboring inventory does not silently retarget
it. Connected-resource crafting pulls from the preferred adjacent inventory
before other adjacent inventories.

Whitelist and Blacklist modes show a nine-slot **Filtered Items** list. Pick
up an item from your inventory and left-click a filter slot to add its item
type without consuming it; right-click a listed item to remove it. Left-click
the mode button to cycle forward or right-click it to cycle backward:

- **Unrestricted** uses normal routing and retains the filtered-items list for later.
- **Whitelist** accepts only the listed item types.
- **Blacklist** accepts everything except the listed item types.
- **Match Contents** accepts item types already present in that inventory.
- **Tools & Equipment** accepts non-stackable items, which covers vanilla and
  modded tools as well as most reusable equipment.

The Filtered Items list is hidden for Unrestricted, Match Contents, and Tools
& Equipment because those modes do not use it.

Player-inventory shift-clicks always try the 3x3 crafting grid first.
Shift-clicking an item out of the crafting grid tries the player inventory
first, regardless of any adjacent-inventory filters. Routing filters are only
applied when the station's clear-to-side-inventories button returns grid items.

When a returned item matches one or more configured filters, those filtered
inventories own the return and unrestricted adjacent inventories are not used
as spillover. The preferred marker breaks ties between multiple matching
filters. If no configured filter matches, the preferred unrestricted inventory
is tried first, followed by the other unrestricted inventories. The Crafting
Station's existing player-inventory fallback remains intact when a filtered
destination cannot accept the item.

Filters apply only to item movement performed by the Crafting Station. They do
not lock the adjacent container and do not affect manual insertion, hoppers,
pipes, or other automation.

This integration works with any inventory that Crafting Station Improved
already recognizes, including GTCEu crates. It remains inactive when Crafting
Station Improved is not installed.

## Building

Use Java 17:

```powershell
.\gradlew.bat build
```

The distributable jar is written to `build/libs/`.
