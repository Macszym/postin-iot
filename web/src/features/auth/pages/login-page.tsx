import { AuthLayout } from '@/components/layout/auth-layout';
import { AuthHeader } from '../components/auth-header';
import { LoginForm } from '../components/login-form';

export function LoginPage() {
  return (
    <AuthLayout>
      <AuthHeader
        title="Welcome back"
        description="Sign in to your account to continue"
      />
      <LoginForm />
    </AuthLayout>
  );
}
