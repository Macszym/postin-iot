import { useState, useCallback } from 'react';
import { useNavigate } from 'react-router-dom';
import { useAuth } from '@/hooks/use-auth';
import { validateEmail, validatePassword } from '../utils/validation';
import type { LoginError } from '@/types/auth';

interface LoginFormState {
  email: string;
  password: string;
  emailError: string | null;
  passwordError: string | null;
  generalError: string | null;
  isSubmitting: boolean;
}

export function useLogin() {
  const { login } = useAuth();
  const navigate = useNavigate();

  const [state, setState] = useState<LoginFormState>({
    email: '',
    password: '',
    emailError: null,
    passwordError: null,
    generalError: null,
    isSubmitting: false,
  });

  const setEmail = useCallback((email: string) => {
    setState((prev) => ({ ...prev, email, emailError: null, generalError: null }));
  }, []);

  const setPassword = useCallback((password: string) => {
    setState((prev) => ({
      ...prev,
      password,
      passwordError: null,
      generalError: null,
    }));
  }, []);

  const getErrorMessage = (error: LoginError): string => {
    switch (error.type) {
      case 'invalid_credentials':
        return 'Invalid email or password';
      case 'common':
        switch (error.error) {
          case 'no_internet':
            return 'No internet connection';
          case 'too_many_requests':
            return 'Too many attempts. Please try again later.';
          default:
            return 'An unexpected error occurred';
        }
    }
  };

  const handleSubmit = useCallback(async () => {
    const emailValidation = validateEmail(state.email);
    const passwordValidation = validatePassword(state.password);

    if (!emailValidation.isValid || !passwordValidation.isValid) {
      setState((prev) => ({
        ...prev,
        emailError: emailValidation.error ?? null,
        passwordError: passwordValidation.error ?? null,
      }));
      return;
    }

    setState((prev) => ({ ...prev, isSubmitting: true, generalError: null }));

    const result = await login(state.email, state.password);

    if (result.success) {
      navigate('/dashboard', { replace: true });
    } else {
      setState((prev) => ({
        ...prev,
        isSubmitting: false,
        generalError: getErrorMessage(result.error),
      }));
    }
  }, [state.email, state.password, login, navigate]);

  return {
    email: state.email,
    password: state.password,
    emailError: state.emailError,
    passwordError: state.passwordError,
    generalError: state.generalError,
    isSubmitting: state.isSubmitting,
    setEmail,
    setPassword,
    handleSubmit,
  };
}
