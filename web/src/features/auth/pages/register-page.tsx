import { AuthLayout } from '@/components/layout/auth-layout';
import { AuthHeader } from '../components/auth-header';
import { RegisterForm } from '../components/register-form';

export function RegisterPage() {
  return (
    <AuthLayout>
      <AuthHeader
        title="Create account"
        description="Get started with PostIn"
      />
      <RegisterForm />
    </AuthLayout>
  );
}
