import { useState, type FormEvent } from "react";
import { ArrowRight, LockKeyhole, Wine } from "lucide-react";

import { Button } from "@/components/ui/button";
import {
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
} from "@/components/ui/card";

import { useLogin } from "./hooks";

export function LoginForm() {
  const [username, setUsername] = useState("");
  const [password, setPassword] = useState("");
  const login = useLogin();

  function submit(event: FormEvent) {
    event.preventDefault();
    login.mutate({ username, password });
  }

  return (
    <Card className="mx-auto max-w-md overflow-hidden border-0 shadow-[0_24px_70px_-40px_rgba(15,23,42,0.5)] ring-1 ring-slate-200/80">
      <div className="bg-slate-950 p-6 text-white"><span className="mb-5 grid size-11 place-items-center rounded-xl bg-white/10"><Wine size={21} /></span><p className="text-xs font-bold uppercase tracking-[0.2em] text-blue-300">Fazy Driks POS</p><CardTitle className="mt-2 text-2xl">Admin sign-in</CardTitle><CardDescription className="mt-2 text-slate-300">Headquarters access to branch sales and stock controls.</CardDescription></div>
      <CardHeader className="pb-3">
        <div className="flex items-center gap-2 text-xs font-semibold text-muted-foreground"><LockKeyhole size={14} /> Secure administrator access</div>
      </CardHeader>
      <CardContent className="pb-6">
        <form className="space-y-3" onSubmit={submit}>
          <div className="grid gap-1">
            <label className="text-sm font-medium" htmlFor="username">
              Username
            </label>
            <input
              id="username"
              className="h-11 rounded-xl border border-input bg-slate-50 px-3 text-sm outline-none focus:border-primary focus:bg-white focus:ring-4 focus:ring-primary/10"
              value={username}
              onChange={(event) => setUsername(event.target.value)}
              autoComplete="username"
              required
            />
          </div>
          <div className="grid gap-1">
            <label className="text-sm font-medium" htmlFor="password">
              Password
            </label>
            <input
              id="password"
              type="password"
              className="h-11 rounded-xl border border-input bg-slate-50 px-3 text-sm outline-none focus:border-primary focus:bg-white focus:ring-4 focus:ring-primary/10"
              value={password}
              onChange={(event) => setPassword(event.target.value)}
              autoComplete="current-password"
              required
            />
          </div>
          {login.isError ? (
            <p role="alert" className="text-sm text-destructive">
              Wrong username or password.
            </p>
          ) : null}
          <Button type="submit" className="h-11 w-full rounded-xl font-bold" disabled={login.isPending}>
            {login.isPending ? "Signing in…" : <>Sign in <ArrowRight size={16} /></>}
          </Button>
        </form>
      </CardContent>
    </Card>
  );
}
