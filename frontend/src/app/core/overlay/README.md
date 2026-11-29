# Overlay core

`frontend/src/app/core/overlay` is an Angular CDK overlay abstraction for opening components dynamically in modal, dropdown, toast, and other floating UI contexts. It centralizes positioning, dismissal behavior, navigation cleanup, data/result passing, and busy-state protection.

The five implementation files separate the system into contracts, profiles, host management, lifecycle handles, and typed dependency injection.

## `overlay.types.ts`

This file defines the shared TypeScript contracts.

- `CloseReason` identifies why an overlay closed:
  - `user` — backdrop, outside click, or Escape
  - `programmatic` — application code explicitly closed it
  - `navigation` — Angular router navigation began
  - `session` — application/session lifecycle, such as logout
- `Trigger` defines supported user-dismiss mechanisms:
  - `escape`
  - `backdrop`
  - `outside`
- `OverlayProfile` describes behavior for a particular overlay type:
  - `config` creates the Angular CDK `OverlayConfig`
  - `dismissOn` lists enabled dismissal triggers
  - `closeOnNavigation` controls router cleanup
  - `beforeClose` optionally prevents a user close
- `OverlayContract<TData, TResult>` documents the input and output types of an overlay component.
- `OverlayComponent` is the structural contract requiring a `contract` property.
- `OverlayClosed<R>` is the event emitted after closure, containing the returned result and close reason.
- `OverlayHandleBase` exposes common handle properties and methods without knowing component-specific result types.
- `OVERLAY_HANDLE` and `OVERLAY_DATA` are Angular injection tokens used to pass services and input data into dynamically opened components.

This type model allows TypeScript to infer both an overlay's input data and its output result.

## `overlay-profiles.ts`

This file provides ready-made overlay configurations.

### Modal profile

`modalProfile()` creates a centered modal with:

- A dark backdrop
- Escape and backdrop dismissal
- Blocked page scrolling
- Automatic closure on navigation
- Panel class `app-modal-panel`

Typical uses include confirmation dialogs, forms, account settings, and destructive-action warnings.

### Dropdown profile

`dropdownProfile(origin)` creates a popup attached to an element.

- It has no backdrop.
- It closes on Escape or outside pointer events.
- It repositions when the page scrolls or layout changes.
- It usually prefers placement below the origin, then flips above.
- It closes automatically on navigation.

Typical uses include user menus, autocomplete lists, contextual actions, and filter panels.

### Toast profile

`toastProfile()` creates a top-center, non-modal notification.

- It has no backdrop.
- It has no user dismissal triggers.
- It has no scrolling behavior.
- It remains open during navigation.

Typical uses include success or error notifications that require an explicit timeout or service-driven close.

## `overlay-host.ts`

`OverlayHost` is the system's main service.

It:

1. Injects Angular CDK's `Overlay`, an `Injector`, and the `Router`.
2. Maintains a stack of all currently open overlays.
3. Creates an CDK `OverlayRef` using the selected profile.
4. Creates an `OverlayHandle`.
5. Adds user-trigger listeners.
6. Creates a child dependency-injection environment.
7. Dynamically attaches a component portal.
8. Returns the handle to the caller.
9. Closes overlays during navigation.
10. Removes disposed handles from the stack.

The child injector provides two values to the opened component:

- `OVERLAY_HANDLE` — control over closing and busy state
- `OVERLAY_DATA` — typed input data supplied by the opener

It creates overlays as Angular component portals, meaning a component is instantiated dynamically outside the normal template hierarchy.

### Navigation behavior

At startup, `OverlayHost` subscribes to `NavigationStart`. When navigation begins, it closes every overlay whose profile has `closeOnNavigation` enabled.

### Closing all overlays

`closeAll()` closes overlays in reverse order, from topmost to bottommost. It also supports filtering, such as closing only navigation-safe overlays or all overlays for a session.

## `overlay-handle.ts`

An `OverlayHandle<R>` represents one open overlay instance.

It provides:

- `busy` — a writable Angular signal used to disable user dismissal
- `closed` — an RxJS observable emitting one final result
- `close()` — closes the overlay and disposes its CDK reference
- `Result` typing — callers receive `R | undefined`
- Close-reason reporting — callers can distinguish navigation, cancellation, or forced closure
- One-time closure — subsequent `close()` calls return `false`
- Busy and guard protection — user-triggered closures are refused when busy or rejected by `beforeClose`

A close without a result, such as clicking a modal backdrop, produces `undefined`.

The handle disposes the overlay and emits the close event before completing `closed`. This makes it suitable for `firstValueFrom()`, subscriptions, or async result handling.

## `overlay-inject.ts`

These helpers simplify Angular dependency injection inside dynamically opened components.

- `injectOverlayHandle<C>()` retrieves the typed handle.
- `injectOverlayData<C>()` retrieves the typed input data.

For example, a confirmation component can use the handle to return `"confirm"` or `"cancel"`, while reading a message and item count from injected data.

The casts are isolated here because Angular's DI tokens cannot preserve generic types. The caller chooses the contract type, while Angular and CDK remain runtime-agnostic.

## Interaction flow

A caller would:

1. Define a component contract with `data` and `result` types.
2. Choose `modalProfile`, `dropdownProfile`, or `toastProfile`.
3. Call `OverlayHost.open(...)`.
4. Receive an `OverlayHandle<TResult>`.
5. Subscribe to `closed` or call `close()` later.
6. Inside the opened component, inject the data and handle.

For example:

- Open a delete-confirmation modal with `{ itemName: 'Project A' }`.
- The component returns `true` for confirm or `undefined` for cancellation.
- Set `busy` to `true` while deleting.
- Escape, backdrop, and navigation-triggered closure are handled automatically.
- Navigation closure produces a `navigation` reason; confirmation closure produces `programmatic`.

## Relationship to existing modal and dropdown components

The existing `shared/components/modal/modal.ts` and `shared/components/dropdown/dropdown.ts` directly use Angular CDK themselves with templates and local state.

The `core/overlay` implementation appears to be a newer, centralized abstraction. Search results show no current call sites for `OverlayHost`, the overlay profile factories, or the typed injection helpers, so this infrastructure is currently mostly isolated from the direct modal and dropdown implementations.

The practical benefit of adopting it would be consistent behavior across dialogs and popups: typed results, shared dismissal rules, router cleanup, busy-state guards, and a central stack instead of repeated CDK setup in every component.
