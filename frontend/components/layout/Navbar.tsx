
export default function Navbar() {

    return (
        <header className="h-16 bg-white border-b flex items-center justify-between px-8">

            <h2 className="text-lg font-semibold text-slate-800">
                Banking Dashboard
            </h2>

            <div className="flex items-center gap-3">

                <div className="w-10 h-10 rounded-full bg-blue-600 text-white flex items-center justify-center font-bold">
                    U
                </div>

                <span className="text-sm font-medium text-slate-700">
                    User
                </span>

            </div>

        </header>
    );
}
