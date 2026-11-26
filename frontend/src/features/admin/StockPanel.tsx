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
    <Card className="overflow-hidden border-0 shadow-[0_12px_45px_-32px_rgba(15,23,42,0.38)] ring-1 ring-slate-200/80">
      <CardHeader>
        <CardTitle>Stock monitor</CardTitle>
        <CardDescription>Every branch, including Nairobi HQ. Restock a drink here.</CardDescription>
      </CardHeader>
      <CardContent className="space-y-5">
        {inventory.data?.some((row) => row.belowThreshold) ? <div className="flex items-center gap-3 rounded-xl border border-red-200 bg-red-50 p-3 text-sm"><span className="size-2 rounded-full bg-destructive" /><span className="font-semibold text-red-900">{inventory.data.filter((row) => row.belowThreshold).length} stock items are below their required level.</span></div> : null}
        <div className="overflow-x-auto rounded-xl border">
        <table className="w-full min-w-[520px] text-left text-sm">
          <thead className="bg-slate-50 text-muted-foreground">
            <tr>
              <th className="px-3 py-3 font-semibold">Branch</th>
              <th className="px-3 py-3 font-semibold">Drink</th>
              <th className="px-3 py-3 font-semibold">Stock health</th>
            </tr>
          </thead>
          <tbody className="divide-y">
            {inventory.data?.map((row) => (
              <tr key={`${row.branchId}-${row.drinkId}`}>
                <td className="px-3 py-3 font-semibold">{row.branchName}</td>
                <td className="px-3 py-3">{row.drinkName}</td>
                <td className="px-3 py-3">
                  <span className={`rounded-full px-2.5 py-1 text-xs font-bold ${row.belowThreshold ? "bg-red-50 text-destructive" : "bg-emerald-50 text-emerald-700"}`}>
                    {row.quantity} units
                  </span>
                  {row.belowThreshold ? (
                    <span className="ml-2 text-xs text-muted-foreground">
                      of {row.threshold} required
                    </span>
                  ) : null}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
        </div>

        <form className="flex flex-wrap items-end gap-3 rounded-xl bg-slate-50 p-4" onSubmit={submit}>
          <div className="grid gap-1">
            <label className="text-sm font-medium" htmlFor="restock-branch">
              Branch
            </label>
            <select
              id="restock-branch"
              className="h-10 rounded-lg border border-input bg-white px-3 text-sm"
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
              className="h-10 rounded-lg border border-input bg-white px-3 text-sm"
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
              className="h-10 w-24 rounded-lg border border-input bg-white px-3 text-sm"
              value={quantity}
              onChange={(event) => setQuantity(event.target.value)}
            />
          </div>
          <Button type="submit" className="h-10 rounded-lg font-bold" disabled={restock.isPending || parsedQuantity < 1}>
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
