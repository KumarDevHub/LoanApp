/**
 * Composable for loan application CRUD via the BFF.
 *
 * All requests go through useApi() which injects the Authorization header
 * automatically.  Every BFF response is wrapped in ApiResponse<T> — this
 * composable unwraps .data before returning.
 */

import type {
  ApiResponse,
  LoanApplicationDTO,
  NewLoanApplicationRequest,
} from "@loan-app/shared";
import { friendlyError } from "@loan-app/shared";

export const useApplications = () => {
  const api = useApi();
  const loading = ref(false);
  const submitting = ref(false);
  const error = ref<string | null>(null);
  const applications = ref<LoanApplicationDTO[]>([]);

  /**
   * Fetch all applications for the authenticated user.
   * Results are stored in `applications` ref.
   */
  const fetchApplications = async (): Promise<void> => {
    loading.value = true;
    error.value = null;
    try {
      const envelope = await api<ApiResponse<LoanApplicationDTO[]>>(
        "/loans/applications",
      );
      applications.value = envelope.data ?? [];
    } catch (err: unknown) {
      error.value = friendlyError(err);
      applications.value = [];
    } finally {
      loading.value = false;
    }
  };

  /**
   * Submit a new loan application.
   * Returns the created DTO on success.
   */
  const submitApplication = async (
    payload: NewLoanApplicationRequest,
  ): Promise<LoanApplicationDTO> => {
    submitting.value = true;
    error.value = null;
    try {
      const envelope = await api<ApiResponse<LoanApplicationDTO>>(
        "/loans/applications",
        { method: "POST", body: payload },
      );
      if (!envelope.data) {
        throw new Error(envelope.message ?? "Submission failed");
      }
      return envelope.data;
    } catch (err: unknown) {
      const msg = friendlyError(err);
      error.value = msg;
      throw new Error(msg);
    } finally {
      submitting.value = false;
    }
  };

  return {
    loading,
    submitting,
    error,
    applications,
    fetchApplications,
    submitApplication,
  };
};
