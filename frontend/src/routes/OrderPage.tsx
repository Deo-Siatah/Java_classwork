import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";

export function OrderPage() {
  return (
    <Card>
      <CardHeader>
        <CardTitle>Place an order</CardTitle>
        <CardDescription>
          Customers pick a branch, choose drinks and check out. Nairobi is orderable only from HQ.
        </CardDescription>
      </CardHeader>
      <CardContent className="text-sm text-muted-foreground">
        Branch selection, the live catalogue and the cart arrive in the next phase.
      </CardContent>
    </Card>
  );
}
