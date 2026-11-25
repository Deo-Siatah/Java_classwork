import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";

export function AdminPage() {
  return (
    <Card>
      <CardHeader>
        <CardTitle>Admin dashboard</CardTitle>
        <CardDescription>
          Sign in with the HQ account to see sales, customer activity and branch stock.
        </CardDescription>
      </CardHeader>
      <CardContent className="text-sm text-muted-foreground">
        The login gate, KPI cards, live alerts and restock controls arrive in a later phase.
      </CardContent>
    </Card>
  );
}
