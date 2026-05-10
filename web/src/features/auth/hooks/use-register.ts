import { useState, useCallback } from 'react';
import { useNavigate } from 'react-router-dom';
import { useAuth } from '@/hooks/use-auth';
import {
  validateEmail,
  validatePassword,
  validateConfirmPassword,
} from '../utils/validation';
import type { RegisterError } from '@/types/auth';

interface RegisterFormState {
  email: string;
  password: string;
  confirmPassword: string;
  emailError: string | null;
  passwordError: string | null;
  confirmPasswordError: string | null;
  generalError: string | null;
  isSubmitting: boolean;
}

export function useRegister() {
  const { register } = useAuth();
  const navigate = useNavigate();

  const [state, setState] = useState<RegisterFormState>({
    email: '',
    password: '',
    confirmPassword: '',
    emailError: null,
    passwordError: null,
    confirmPasswordError: null,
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

  const setConfirmPassword = useCallback((confirmPassword: string) => {
    setState((prev) => ({
      ...prev,
      confirmPassword,
      confirmPasswordError: null,
      generalError: null,
    }));
  }, []);

  const getErrorMessage = (error: RegisterError): string => {
    switch (error.type) {
      case 'email_already_used':
        return 'This email is already registered';
      case 'weak_password':
        return 'Password is too weak';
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
    const confirmValidation = validateConfirmPassword(
      state.password,
      state.confirmPassword
    );

    if (
      !emailValidation.isValid ||
      !passwordValidation.isValid ||
      !confirmValidation.isValid
    ) {
      setState((prev) => ({
        ...prev,
        emailError: emailValidation.error ?? null,
        passwordError: passwordValidation.error ?? null,
        confirmPasswordError: confirmValidation.error ?? null,
      }));
      return;
    }

    setState((prev) => ({ ...prev, isSubmitting: true, generalError: null }));

    const result = await register(state.email, state.password);

    if (result.success) {
      navigate('/dashboard', { replace: true });
    } else {
      setState((prev) => ({
        ...prev,
        isSubmitting: false,
        generalError: getErrorMessage(result.error),
      }));
    }
  }, [state.email, state.password, state.confirmPassword, register, navigate]);

  return {
    email: state.email,
    password: state.password,
    confirmPassword: state.confirmPassword,
    emailError: state.emailError,
    passwordError: state.passwordError,
    confirmPasswordError: state.confirmPasswordError,
    generalError: state.generalError,
    isSubmitting: state.isSubmitting,
    setEmail,
    setPassword,
    setConfirmPassword,
    handleSubmit,
  };
}
