# Form duplication review and refactoring proposal

This document reviews the app's reactive forms and proposes a small, incremental way to reduce duplication. It is an analysis and recommendation, not an implementation plan that requires replacing feature-specific form logic.

## Forms reviewed

The app has login and registration forms in [login.html](../frontend/src/app/features/auth/pages/login/login.html) and [register.html](../frontend/src/app/features/auth/pages/register/register.html); a profile form in [account.html](../frontend/src/app/features/account/account.html); and change-email, change-password, and delete-account forms in [change-email.html](../frontend/src/app/features/account/components/change-email/change-email.html), [change-password.html](../frontend/src/app/features/account/components/change-password/change-password.html), and [delete-account.html](../frontend/src/app/features/account/components/delete-account/delete-account.html). The typed confirmation input in [confirm-dialogue.html](../frontend/src/app/shared/components/confirm-dialogue/confirm-dialogue.html) is form-like, but is not a `FormGroup` submission form.

## Findings

1. **Form submission state and validation flow are repeated.** Login, registration, and profile editing each track state, check validity, mark controls touched, and handle success/error transitions. The account security forms repeat some of this state and error-update code, but their handlers currently only set a submitting state.

2. **Field styling is repeated in templates.** The same long Tailwind class string is passed to many `app-text-field` instances. The account security forms do already share [form-styles.scss](../frontend/src/app/features/account/components/form-styles.scss), but the individual fields still repeat their styles.

3. **Some field-error bookkeeping duplicates the text-field component.** [text-field.ts](../frontend/src/app/shared/components/text-field/text-field.ts) already reads control errors using `getFormErrorMessage`, and [text-field.html](../frontend/src/app/shared/components/text-field/text-field.html) displays them. Several forms separately maintain `fieldErrors` and call `updateFieldErrors()`, even though those values are not displayed in their templates. The exception is the password-mismatch message; server-side field errors also need a display path.

4. **Server field errors are stored but not visibly connected to fields.** Login and registration map backend errors into `fieldErrors`, but their templates do not bind those values to the fields. A user may therefore not see those mapped validation errors.

5. **Error-message translation is inconsistent.** Login and registration translate their error keys before passing them to `app-text-field`; account forms pass keys from [form-error-messages.ts](../frontend/src/app/shared/forms/form-error-messages.ts) directly. Since the text-field component displays the supplied message as-is, account validation can show untranslated keys. Translating once at construction can also leave messages stale if the language changes while the form is open.

6. **There are duplicated validators and password-policy code.** `notBlank` and `notWhitespace` both reject strings whose trimmed value is empty. The registration form also defines password rules and an `isStrongPassword` method, while its actual control validators only enforce required, minimum length, and non-blank.

7. **The security forms are not yet connected to operations.** Change-email, change-password, and delete-account submission handlers currently only change local state. No API request or completion/error path follows. A shared service can standardize submission state, but it cannot replace the missing feature-specific API behavior.

## Recommended design

Keep each form's `FormGroup`, validators, and submit operation in its owning component: those differ by feature and are poor candidates for a generic service. The app already has shared validation helpers and error-key definitions; avoid duplicating those in a new service.

A small **component-scoped submission-state service** could centralize the repeated “ignore duplicate submit / touch invalid controls / update status” behavior. Scope it to each form component, not the application root, so independent forms cannot share submission state.

```ts
import { Injectable, signal } from '@angular/core';
import { AbstractControl } from '@angular/forms';

export type FormSubmitStatus = 'idle' | 'submitting' | 'success' | 'error';

@Injectable()
export class FormSubmissionService {
  readonly status = signal<FormSubmitStatus>('idle');

  begin(form: AbstractControl): boolean {
    if (this.status() === 'submitting') {
      return false;
    }

    if (form.invalid) {
      form.markAllAsTouched();
      this.status.set('error');
      return false;
    }

    this.status.set('submitting');
    return true;
  }

  succeed(): void {
    this.status.set('success');
  }

  fail(): void {
    this.status.set('error');
  }

  reset(): void {
    this.status.set('idle');
  }
}
```

### Usage with existing forms

For login, registration, and profile editing, provide the service on the form component and use it at the start of submit. Keep each feature's API calls and error-specific behavior in that component.

```ts
@Component({
  // Existing component metadata
  providers: [FormSubmissionService]
})
export class Login {
  readonly submission = inject(FormSubmissionService);

  login(): void {
    if (!this.submission.begin(this.form)) return;

    this.authService.login(this.form.getRawValue()).subscribe({
      next: () => {
        // Keep login's existing user-loading and navigation flow.
        this.submission.succeed();
      },
      error: (error) => {
        this.submission.fail();
        // Keep login-specific backend error handling here.
      }
    });
  }
}
```

The template can use `submission.status()` for its busy state and button label. Registration should retain its backend conflict/error mapping; profile editing should retain `hasChanges()` and its profile refresh behavior. The account security forms should use the service only once their submit handlers have real API operations and completion/error handling.

For styling, prefer making the shared [TextFieldComponent](../frontend/src/app/shared/components/text-field/text-field.ts) provide the common input class by default, while allowing callers to override it for checkboxes or special layouts. For errors, standardize on translation keys and translate them at display time in the shared field component; keep backend-provided messages as a distinct error path. That would make the existing shared component and error-key registry do more of the work, rather than adding a broad “form service” that has to understand every form's fields.

**In short:** a small, locally scoped submission-state service is reasonable. Form definitions should remain feature-specific; shared rendering, styles, and field-error display are better handled by the existing shared form components and utilities.
