
import type { TranslocoService } from '@jsverse/transloco';
import type { HttpErrorResponse } from '@angular/common/http';
import { readBackendError } from '@/shared/validators/form.validators';
import { serverErrorMessageKey } from '../forms/form-error-messages';

export function handleServerError(error: HttpErrorResponse, transloco: TranslocoService): string {
  return transloco.translate(serverErrorKey(error));
}

/** For templates that translate the key themselves, so the message follows the language. */
export function serverErrorKey(error: HttpErrorResponse): string {

  if (error.status >= 500) {
    return 'errors.serverError';
  }

  const backendError = readBackendError(error);

  return serverErrorMessageKey(backendError?.code || 'UNKNOWN_ERROR');
}
