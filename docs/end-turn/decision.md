# Decision: warn about starving colonies on the End Turn screen

## Problem

The End Turn screen lists units without orders. It says nothing about a colony
that is about to lose a colonist to starvation. FreeCol does report low food at
the start of a turn, but nothing checks again at the last moment, for example
after the player has moved farmers to other work.

## Options

| Strategy | What it would mean | Why (not) |
| --- | --- | --- |
| Do nothing | Keep the screen as it is | No risk, but the problem stays |
| **Extend in place** | Add colony warnings to the current screen | Small and low risk, reuses `Colony.getStarvationTurns()` |
| Wrap | Put a new screen in front of the old one | Two screens for one action |
| Reengineer | Restructure the client `InGameController` first | Large and risky for one warning |
| Replace or migrate | Rebuild the interface with a newer toolkit | Far beyond this problem |

## Decision

Extend the existing screen. This is perfective maintenance: the software works,
and we improve its usability.

## Behaviour

- The screen opens if units are waiting **or** a colony will starve this turn.
- Selecting a colony closes the screen and opens that colony. Ending the turn
  again repeats the check.
- The player can still end the turn without fixing the problem.
- The "End Turn Dialog" option still turns the whole screen off.
