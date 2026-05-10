interface AuthHeaderProps {
  title: string;
  description?: string;
}

export function AuthHeader({ title, description }: AuthHeaderProps) {
  return (
    <div className="flex flex-col items-center gap-3 mb-8">
      <img src="/logo.png" alt="PostIn" className="h-14" />
      <h1 className="font-heading text-2xl font-semibold mt-4">{title}</h1>
      {description && (
        <p className="text-muted-foreground text-center">{description}</p>
      )}
    </div>
  );
}
