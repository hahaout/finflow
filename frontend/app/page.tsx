"use client";

import Button from "@/components/ui/Button";

export default function Home() {

    const handleClick = () => {
        alert("Welcome to FinFlow!");
    };

    return (
        <main>
            <h1>FinFlow</h1>

            <Button
                label="Get Started"
                onClick={handleClick}
            />
        </main>
    );
}