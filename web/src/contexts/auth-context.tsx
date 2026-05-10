import { createContext, useEffect, useState, useCallback, type ReactNode } from 'react';
import { onAuthStateChanged } from 'firebase/auth';
import { auth } from '@/lib/firebase';
import type { User, AuthState, LoginError, RegisterError } from '@/types/auth';
import type { Result } from '@/types/common';
import * as authService from '@/services/auth-service';

interface AuthContextType {
  authState: AuthState;
  user: User | null;
  isLoading: boolean;
  isAuthenticated: boolean;
  login: (email: string, password: string) => Promise<Result<void, LoginError>>;
  register: (email: string, password: string) => Promise<Result<void, RegisterError>>;
  logout: () => Promise<void>;
}

export const AuthContext = createContext<AuthContextType | null>(null);

interface AuthProviderProps {
  children: ReactNode;
}

export function AuthProvider({ children }: AuthProviderProps) {
  const [authState, setAuthState] = useState<AuthState>({ status: 'loading' });

  useEffect(() => {
    const unsubscribe = onAuthStateChanged(auth, (firebaseUser) => {
      if (firebaseUser) {
        const user: User = {
          uid: firebaseUser.uid,
          email: firebaseUser.email,
        };
        setAuthState({ status: 'authenticated', user });
      } else {
        setAuthState({ status: 'unauthenticated' });
      }
    });

    return unsubscribe;
  }, []);

  const login = useCallback(async (email: string, password: string) => {
    return authService.signIn(email, password);
  }, []);

  const register = useCallback(async (email: string, password: string) => {
    return authService.signUp(email, password);
  }, []);

  const logout = useCallback(async () => {
    await authService.signOut();
  }, []);

  const user = authState.status === 'authenticated' ? authState.user : null;
  const isLoading = authState.status === 'loading';
  const isAuthenticated = authState.status === 'authenticated';

  return (
    <AuthContext.Provider
      value={{
        authState,
        user,
        isLoading,
        isAuthenticated,
        login,
        register,
        logout,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
}
