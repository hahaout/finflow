"use client";

import { useState } from "react";

export default function BalanceCard() {

    const [balance,setBalance] = useState(1000)

    return (
        <div>
            <h2>Balance: {balance}</h2>

            <button onClick={()=>setBalance(balance+100)}>Add Balance</button>
        </div>
    )

}