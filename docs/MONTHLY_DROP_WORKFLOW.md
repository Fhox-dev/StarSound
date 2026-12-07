# Monthly drop workflow

## When this workflow starts

Monthly classification is inactive before stable `1.0.0` and in non-release builds. At the start of an Iride task, read the app version and build type once. Do not repeatedly inspect them while editing.

Starting with stable `1.0.0` release builds, treat every requested product change as part of the next monthly drop by default. Only a change the user explicitly calls a bug fix, hotfix, or security fix can bypass the monthly schedule. Do not guess from the implementation whether a change is a fix.

## While implementing changes

Keep programming responsive: do not run a background diff scanner, extra build, or release audit after each edit. Implement the change, then register it in the matching `MonthlyDrop` in `MonthlyDropSchedule`. Each entry has a stable ID and string resources for a user-facing title and description. Add English by default and keep Italian aligned.

Guard the feature with `MonthlyDropSchedule.isFeatureActive(featureId)`. In Compose, pass `rememberMonthlyDropTime()` as the date so an open screen updates when the month changes. Features can ship early and activate at 00:00 on day 1 in the device's local timezone. If the device clock moves before that month, the feature becomes unavailable again.

## Preparing a release

When asked to prepare a monthly release, inspect the complete task diff once. Identify every user-visible addition, visual change, and behavior change. Confirm each belongs to the upcoming monthly drop and has a gate. Keep only explicitly requested urgent fixes outside that gate. Remove temporary code for the previous drop only after its activation month has passed and the user-visible change is part of the normal baseline.

Write the user-facing entries from that same diff when preparing the release. Use one `MonthlyDrop` per month. Its entries both control activation and supply the list of changes shown to users. Choose the first drop's month when preparing the first stable release.

The APK updater may download a release ahead of time. Monthly gates, not download timing or APK installation, control when scheduled changes appear. Urgent fixes can still be delivered immediately when explicitly requested.

## User-facing explanation

The Home highlight and About link open the same panel, which lists the entries for the current local month. The highlight stays visible throughout that month. If the installed app has no entries scheduled for the current month, the Home highlight is hidden and About opens the guide. The guide explains the release day, local midnight activation, downloads, roaming confirmation, and Android installation.
