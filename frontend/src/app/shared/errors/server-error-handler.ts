
import type { TranslocoService } from '@jsverse/transloco';
import type { HttpErrorResponse } from '@angular/common/http';
import { readBackendError } from '@/shared/validators/form.validators';
import { translateServerErrorMessage } from '../forms/form-error-messages';

export function handleServerError(error: HttpErrorResponse, transloco: TranslocoService): string {

  if (error.status >= 500) {
    return transloco.translate('errors.serverError');
  }

  const backendError = readBackendError(error);

  return translateServerErrorMessage(backendError?.code || 'UNKNOWN_ERROR', transloco);
}
