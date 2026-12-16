# Live updates without the step count notification

## Intent

Keep the home-screen widgets current every few seconds without today's steps sitting in a
notification. Today one switch ("Show step count") does both: it runs the counting service,
which makes everything live, and shows the steps notification.

## Constraint

Live updates need the foreground service, and Android lets that run only with a notification.
The app cannot hide it: a channel the app creates as "none" is raised back to "low" for a
foreground service. Only the user can block the channel, in Android's settings, after which
the service keeps running and nothing shows. The app can make the notification as small as
possible and take the user straight to that page.

## Goals

- A "Live updates" switch that runs the counting service on its own.
- "Show step count" decides only whether the notification shows today's steps.
- With live updates on and the step count off, the notification is minimal and one tap away
  from being hidden for good.

## Non-goals

- Updates more often than every 15 minutes with live updates off.
- Hiding the notification without the user's one visit to Android's settings.

## Approaches

1. **Two switches, a minimal channel, and a link to hide it** (picked). The service shows
   either today's steps on the existing "Step count" channel or a minimal note on a new
   "Background counting" channel, and Settings links to that channel's page in Android.
2. One switch with three choices (off / live / live with steps). Same behaviour, but a
   choice dialog is a less direct way to show two independent things.
3. Keep one switch and only explain how to block the channel. No code, but the steps
   notification and live updates stay tied together, which is what the user asked to change.

## Design

Settings, Notifications section:

```
Live updates                          [on]
Widgets update every few seconds.

Show step count                       [off]
Today's steps in an always-on notification.

  Android needs a small notification while live
  updates run. Hide it in Android settings  →
```

- **Live updates** (new setting, `live_updates`) starts and stops the service; it decides the
  counting mode (continuous or periodic) in place of "Show step count".
- **Show step count** is greyed out while live updates are off and keeps its stored value.
- **Both on:** today's steps notification, unchanged.
- **Live updates only:** the service posts, under the same notification id, a minimal
  notification on the "Background counting" channel (low importance, no step number; Android
  raises a foreground service's channel below low to low, so it cannot be smaller). The channel
  is created only when first needed, because Android unblocks a channel the user blocked before
  it ever carried a foreground service notification. It switches between the two notifications while
  running when "Show step count" changes.
- **The hide row** shows while live updates are on, the step count is off, and the
  "Background counting" channel is not yet blocked (rechecked when Settings comes back to
  the front). It opens that channel's page in Android's settings.
- **Live updates off:** periodic counting every 15 minutes, no service, no notification. The
  15-minute note under the switches shows in this case.
- **Existing users:** with no `live_updates` stored, it takes the value of "Show step count",
  so anyone who had it on keeps both on.
- The rollover alarm, the Today screen's "notifications are off" hint and the counting mode
  read "live updates" (and "live updates and show step count" for the hint) instead of
  "show step count".

## Left to the builder

Wording of the minimal notification and the channel name; test structure.
