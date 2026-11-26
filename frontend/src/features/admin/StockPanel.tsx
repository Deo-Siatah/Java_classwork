import { useState, type FormEvent } from "react";

import { Button } from "@/components/ui/button";
import {
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
} from "@/components/ui/card";
import { apiErrorMessage } from "@/features/order/hooks";

import { useAllBranches, useAllInventory, useDrinks, useRestock } from "./hooks";

/** Stock across every branch, plus the restock form supervisors use to top a row up. */
export function StockPanel() {
  const inventory = useAllInventory();
  const branches = useAllBranches();
  const drinks = useDrinks();
  const restock = useRestock();

  const [branchId, setBranchId] = useState<number | null>(null);
  const [drinkId, setDrinkId] = useState<number | null>(null);
  const [quantity, setQuantity] = useState("12");

  const branchOptions = branches.data ?? [];
  const drinkOptions = drinks.data ?? [];
  const selectedBranchId = branchId ?? branchOptions[0]?.branchId ?? null;
  const selectedDrinkId = drinkId ?? drinkOptions[0]?.drinkId ?? null;
  const parsedQuantity = Number.parseInt(quantity, 10);

  function submit(event: FormEvent) {
    event.preventDefault();
    if (selectedBranchId === null || selectedDrinkId === null || parsedQuantity < 1) {
      return;
    }
    restock.mutate({ branchId: selectedBranchId, drinkId: selectedDrinkId, quantity: parsedQuantity });
  }

  return (
    <Card>
      <CardHeader>
        <CardTitle>Stock monitor</CardTitle>
        <CardDescription>Every branch, including Nairobi HQ. Restock a drink here.</CardDescription>
      </CardHeader>
      <CardContent className="space-y-4">
        <table className="w-full text-left text-sm">
          <thead className="text-muted-foreground">
            <tr>
              <th className="pb-2 font-medium">Branch</th>
              <th className="pb-2 font-medium">Drink</th>
              <th className="pb-2 font-medium">Stock</th>
            </tr>
          </thead>
          <tbody className="divide-y">
            {inventory.data?.map((row) => (
              <tr key={`${row.branchId}-${row.drinkId}`}>
                <td className="py-2">{row.branchName}</td>
                <td className="py-2">{row.drinkName}</td>
                <td className="py-2">
                  <span className={row.belowThreshold ? "font-medium text-destructive" : ""}>
                    {row.quantity} units
                  </span>
                  {row.belowThreshold ? (
                    <span className="ml-2 text-xs uppercase tracking-wide text-destructive">
                      below {row.threshold}
                    </span>
                  ) : null}
                </td>
              </tr>
            ))}
          </tbody>
        </table>

        <form className="flex flex-wrap items-end gap-2 border-t pt-4" onSubmit={submit}>
          <div className="grid gap-1">
            <label className="text-sm font-medium" htmlFor="restock-branch">
              Branch
            </label>
            <select
              id="restock-branch"
              className="h-10 rounded-md border border-input bg-background px-3 text-sm"
              value={selectedBranchId ?? ""}
              onChange={(event) => setBranchId(Number(event.target.value))}
            >
              {branchOptions.map((branch) => (
                <option key={branch.branchId} value={branch.branchId}>
                  {branch.branchName}
                </option>
              ))}
            </select>
          </div>
          <div className="grid gap-1">
            <label className="text-sm font-medium" htmlFor="restock-drink">
              Drink
            </label>
            <select
              id="restock-drink"
              className="h-10 rounded-md border border-input bg-background px-3 text-sm"
              value={selectedDrinkId ?? ""}
              onChange={(event) => setDrinkId(Number(event.target.value))}
            >
              {drinkOptions.map((drink) => (
                <option key={drink.drinkId} value={drink.drinkId}>
                  {drink.brandName}
                </option>
              ))}
            </select>
          </div>
          <div className="grid gap-1">
            <label className="text-sm font-medium" htmlFor="restock-quantity">
              Quantity
            </label>
            <input
              id="restock-quantity"
              type="number"
              min={1}
              className="h-10 w-24 rounded-md border border-input bg-background px-3 text-sm"
              value={quantity}
              onChange={(event) => setQuantity(event.target.value)}
            />
          </div>
          <Button type="submit" disabled={restock.isPending || parsedQuantity < 1}>
            {restock.isPending ? "Restocking…" : "Restock"}
          </Button>
        </form>

        {restock.isError ? (
          <p role="alert" className="text-sm text-destructive">
            {apiErrorMessage(restock.error, "Could not restock this drink.")}
          </p>
        ) : null}
      </CardContent>
    </Card>
  );
}
