import { Link } from "react-router-dom";

import { Button } from "@/components/ui/button";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";

export function NotFoundPage() {
  return (
    <Card>
      <CardHeader>
        <CardTitle>Page not found</CardTitle>
        <CardDescription>That address does not lead anywhere in this app.</CardDescription>
      </CardHeader>
      <CardContent>
        <Button asChild>
          <Link to="/order">Back to ordering</Link>
        </Button>
      </CardContent>
    </Card>
  );
}
