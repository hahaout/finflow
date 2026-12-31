"use client";

import { useState, type ChangeEvent, type FormEvent } from "react";
import api from "@/lib/api";
import axios from "axios";

interface RegisterForm {
  fullName: string;
  email: string;
  password: string;
}

export default function RegisterPage() {
  const [formData, setFormData] = useState<RegisterForm>({
    fullName: "",
    email: "",
    password: "",
  });

  const [loading, setLoading] = useState(false);
  const [message, setMessage] = useState("");

  function handleChange(e: ChangeEvent<HTMLInputElement>) {
    setFormData((prev) => ({
      ...prev,
      [e.target.name]: e.target.value,
    }));
  }

  async function handleSubmit(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();

    setLoading(true);
    setMessage("");

    try {
      const response = await api.post(
        "/api/customers",
        formData
      );

      setMessage("Registration successful!");

      console.log("Customer created:", response.data);

      setFormData({
        fullName: "",
        email: "",
        password: "",
      });

    } catch (error) {
    if (axios.isAxiosError(error)) {
      console.error("Status:", error.response?.status);
      console.error("Response:", error.response?.data);
      console.error("Request URL:", error.config?.url);
      console.error("Error:", error.message);

      setMessage(
        error.response?.data?.message || error.message
      );
    } else {
      console.error(error);
      setMessage("Something went wrong.");
    }
  } finally {
    setLoading(false);
  }
  }

  return (
    <div className="mx-auto max-w-md p-8">
      <h1 className="mb-6 text-2xl font-bold">
        Create Account
      </h1>

      <form onSubmit={handleSubmit} className="space-y-4">

        <input
          name="fullName"
          type="text"
          placeholder="Full name"
          value={formData.fullName}
          onChange={handleChange}
          required
          className="w-full rounded border p-3"
        />

        <input
          name="email"
          type="email"
          placeholder="Email"
          value={formData.email}
          onChange={handleChange}
          required
          className="w-full rounded border p-3"
        />

        <input
          name="password"
          type="password"
          placeholder="Password"
          value={formData.password}
          onChange={handleChange}
          required
          className="w-full rounded border p-3"
        />

        <button
          type="submit"
          disabled={loading}
          className="w-full rounded bg-blue-600 p-3 text-white"
        >
          {loading ? "Registering..." : "Register"}
        </button>

        {message && <p>{message}</p>}

      </form>
    </div>
  );
}