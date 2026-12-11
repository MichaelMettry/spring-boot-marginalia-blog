import { useState, type FormEvent } from "react";
import { Button, Card, CardBody, Input } from "@nextui-org/react";
import { Link, useLocation, useNavigate } from "react-router-dom";
import { useAuth } from "../hooks/useAuth";
import { usePageTitle } from "../hooks/usePageTitle";
import { toApiError } from "../services/apiService";

export default function LoginPage() {
  usePageTitle("Sign in");
  const { login } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const redirectTo = (location.state as { from?: string } | null)?.from ?? "/";

  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const handleSubmit = async (event: FormEvent) => {
    event.preventDefault();
    setBusy(true);
    setError(null);
    try {
      await login(email, password);
      navigate(redirectTo, { replace: true });
    } catch (failure) {
      setError(toApiError(failure).message);
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="mx-auto max-w-md">
      <Card shadow="sm">
        <CardBody className="space-y-5 p-8">
          <h1 className="font-serif text-3xl font-semibold">Sign in</h1>
          <form onSubmit={handleSubmit} className="space-y-4">
            <Input type="email" label="Email" value={email} onValueChange={setEmail} autoComplete="email" isRequired />
            <Input
              type="password"
              label="Password"
              value={password}
              onValueChange={setPassword}
              autoComplete="current-password"
              isRequired
            />
            {error && (
              <p role="alert" className="text-sm text-danger">
                {error}
              </p>
            )}
            <Button type="submit" color="primary" fullWidth isLoading={busy}>
              Sign in
            </Button>
          </form>
          <p className="text-sm text-stone-600">
            New here?{" "}
            <Link to="/register" className="text-primary underline">
              Create an author account
            </Link>
          </p>
        </CardBody>
      </Card>
    </div>
  );
}
