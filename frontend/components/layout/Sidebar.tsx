
import Link from "next/link";

export default function Sidebar() {

    return (
        <aside className="w-64 min-h-screen bg-slate-900 text-white p-6">

            <h1 className="text-2xl font-bold mb-10">
                FinFlow
            </h1>

            <nav className="flex flex-col gap-4">

                <Link href="/dashboard"
                    className="hover:bg-slate-700 p-3 rounded-lg">
                    Dashboard
                </Link>

                <Link href="/accounts"
                    className="hover:bg-slate-700 p-3 rounded-lg">
                    Accounts
                </Link>

                <Link href="/transfers"
                    className="hover:bg-slate-700 p-3 rounded-lg">
                    Transfers
                </Link>

                <Link href="/transactions"
                    className="hover:bg-slate-700 p-3 rounded-lg">
                    Transactions
                </Link>

            </nav>

        </aside>
    );
}
