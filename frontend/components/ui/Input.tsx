
interface InputProps {
    label: string;
    type: string;
    placeholder: string;
}

export default function Input({
    label,
    type,
    placeholder
}: InputProps) {

    return (
        <div className="flex flex-col gap-2">
            <label className="text-sm font-medium text-gray-700">
                {label}
            </label>

            <input
                type={type}
                placeholder={placeholder}
                className="rounded-lg border border-gray-300 px-4 py-2 outline-none focus:border-blue-500 focus:ring-2 focus:ring-blue-100"
            />
        </div>
    );
}
