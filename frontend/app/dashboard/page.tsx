"use client";

import { useRouter } from "next/navigation";
import ProtectedRoute from "@/components/ProtectedRoute";
import { logout } from "@/lib/auth";

export default function DashboardPage() {
  const router = useRouter();

  function handleLogout() {
    logout();
    router.replace("/login");
  }

  return (
    <ProtectedRoute>
      <main>
        <h1>FinFlow Dashboard</h1>

        <p>Welcome to your dashboard.</p>

        <button onClick={handleLogout}>
          Logout
        </button>
      </main>
    </ProtectedRoute>
  );
}