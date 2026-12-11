import { Button } from "@nextui-org/react";
import { Link } from "react-router-dom";
import { EmptyState } from "../components/Feedback";
import { usePageTitle } from "../hooks/usePageTitle";

export default function NotFoundPage() {
  usePageTitle("Not found");
  return (
    <EmptyState title="There is nothing at this address">
      <Button as={Link} to="/" color="primary" variant="flat" className="mt-3">
        Back to the home page
      </Button>
    </EmptyState>
  );
}
