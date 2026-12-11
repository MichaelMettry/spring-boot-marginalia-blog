import { useState, type FormEvent } from "react";
import { Button, Card, CardBody, Input } from "@nextui-org/react";
import { Link, useNavigate } from "react-router-dom";
import { useAuth } from "../hooks/useAuth";
import { usePageTitle } from "../hooks/usePageTitle";
import { toApiError, type ApiError } from "../services/apiService";

export default function RegisterPage() {
  usePageTitle("Join");
  const { register } = useAuth();
  const navigate = useNavigate();

  const [name, setName] = useState("");
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState<ApiError | null>(null);
  const [busy, setBusy] = useState(false);

  const handleSubmit = async (event: FormEvent) => {
    event.preventDefault();
    setBusy(true);
    setError(null);
    try {
      await register(name, email, password);
      navigate("/my-posts", { replace: true });
    } catch (failure) {
      setError(toApiError(failure));
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="mx-auto max-w-md">
      <Card shadow="sm">
        <CardBody className="space-y-5 p-8">
          <div>
            <h1 className="font-serif text-3xl font-semibold">Join Marginalia</h1>
            <p className="mt-1 text-sm text-stone-600">
              New accounts are authors: you can write posts and send them for review.
            </p>
          </div>
          <form onSubmit={handleSubmit} className="space-y-4" noValidate>
            <Input
              label="Name"
              value={name}
              onValueChange={setName}
              autoComplete="name"
              isRequired
              isInvalid={Boolean(error?.fieldMessage("name"))}
              errorMessage={error?.fieldMessage("name")}
            />
            <Input
              type="email"
              label="Email"
              value={email}
              onValueChange={setEmail}
              autoComplete="email"
              isRequired
              isInvalid={Boolean(error?.fieldMessage("email"))}
              errorMessage={error?.fieldMessage("email")}
            />
            <Input
              type="password"
              label="Password"
              description="At least 8 characters"
              value={password}
              onValueChange={setPassword}
              autoComplete="new-password"
              isRequired
              isInvalid={Boolean(error?.fieldMessage("password"))}
              errorMessage={error?.fieldMessage("password")}
            />
            {error && error.errors.length === 0 && (
              <p role="alert" className="text-sm text-danger">
                {error.message}
              </p>
            )}
            <Button type="submit" color="primary" fullWidth isLoading={busy}>
              Create account
            </Button>
          </form>
          <p className="text-sm text-stone-600">
            Already have an account?{" "}
            <Link to="/login" className="text-primary underline">
              Sign in
            </Link>
          </p>
        </CardBody>
      </Card>
    </div>
  );
}
