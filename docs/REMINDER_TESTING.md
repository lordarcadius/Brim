# Testing reminders by hand

Unit tests cover the planner, the engine and the coordinator. These checks cover what only a real device shows: Doze, reboots, permissions and clock changes. Use a debug build; the commands assume `adb` is on the path.

```sh
PKG=com.vipuljha.brim
```

## Debug tools

Settings → About → Design Lab → **Reminder tools**:

- **Fire a reminder now** in any of the five styles.
- **Remind every minute** sets the interval to 1 minute (switch it off to go back to 1 hour).
- **App time** moves the app's clock forward by an hour or a day. Alarms still fire at the matching real time. Reset when done.
- **Add 90 days of sample data** fills History and the Dashboard. It does nothing if there's already history before today.

## Is the alarm set?

```sh
adb shell dumpsys alarm | grep -A3 "walarm\*:$PKG.action.REMINDER_ALARM"
```

Expect exactly one alarm, with `origWhen` at the time Home shows for the next reminder:

- `RTC_WAKEUP` with `exactAllowReason=permission` when exact alarms are allowed;
- an `ALARM_CLOCK` entry for the Alarm style;
- `window=300000` (a 5-minute window) when exact alarms are denied.

## Does it fire?

Jump the clock to a few seconds before the alarm and wait. A clock change reschedules the reminder to one minute after the jump, and it must post when that alarm fires:

```sh
WHEN=$(adb shell dumpsys alarm | grep -B1 "walarm\*:$PKG.action.REMINDER_ALARM" | grep -o "origWhen [0-9]*" | cut -d' ' -f2)
adb shell cmd alarm set-time $((WHEN - 4000))
# about a minute later:
adb shell dumpsys notification --noredact | grep -A40 "pkg=$PKG" | grep android.title
adb shell cmd alarm set-time $(date +%s%3N)   # back to real time
```

Do this on a release build too: it's the only check that runs the real alarm through R8.

## Permissions

| Case | Command | Expected |
|---|---|---|
| Full-screen denied (as on a Play install) | `adb shell appops set $PKG USE_FULL_SCREEN_INTENT deny` | Full screen and Alarm styles post on `reminder_sticky_heads_up` instead, and the Reliability screen lists full-screen access. Undo with `allow`. |
| Exact alarms denied | `adb shell appops set $PKG SCHEDULE_EXACT_ALARM deny` | The alarm becomes a 5-minute window; Home shows "Reminders may come late". Undo with `allow`. |
| Notifications denied | `adb shell pm revoke $PKG android.permission.POST_NOTIFICATIONS` | Nothing posts; Home shows "Reminders can't appear" with a way to fix it. |

## Doze and standby

```sh
adb shell dumpsys deviceidle force-idle      # Doze now
adb shell dumpsys deviceidle unforce         # back to normal
adb shell am set-standby-bucket $PKG rare    # or restricted
adb shell cmd appops set $PKG RUN_ANY_IN_BACKGROUND ignore   # restricted battery
```

With exact alarms allowed the reminder should still arrive on time while idle. With the restricted bucket or restricted battery Android may hold it back; the Reliability screen should list the problem.

## Reboot, update and recents

- `adb reboot`: the alarm comes back at the same time once `BOOT_COMPLETED` arrives. That can take up to a minute after boot.
- `adb install -r` of a new build: `MY_PACKAGE_REPLACED` puts the alarm back.
- Swiping Brim away in Recents leaves the alarm in place. **Force stop** removes every alarm until the app is opened again; that's Android's rule, not a bug.

## Clock and time zone

```sh
adb shell cmd alarm set-timezone America/Los_Angeles
adb shell cmd alarm set-timezone Asia/Calcutta
```

Active hours follow the phone's current zone. If the new zone puts now outside active hours, an open reminder closes as missed and the next one lands at the start of active hours.

## Sticky reminders

1. Settings → Reminders → Style → **Stays until you answer**, then turn on **Bring it back if I swipe it away**.
2. Fire a Sticky reminder from the Design Lab and swipe it away. It comes back quietly after about 2 seconds, at most 3 times. With the switch off, a swipe records the reminder as skipped.

## Alarm style on Android 17

```sh
adb shell cmd audio set-enable-hardening true
```

Fire an Alarm reminder with the screen off. It should ring on the alarm stream and stop after the timeout (2 minutes by default), leaving a quiet reminder that stays.
