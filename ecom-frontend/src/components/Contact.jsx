import React, { useState } from "react";
import { FaEnvelope, FaMapMarkedAlt, FaPhone } from "react-icons/fa";
import toast from "react-hot-toast";

const Contact = () => {
  const [name, setName] = useState("");
  const [email, setEmail] = useState("");
  const [message, setMessage] = useState("");
  const [submitted, setSubmitted] = useState(false);

  const handleSubmit = (e) => {
    e.preventDefault();
    if (!name.trim() || !email.trim() || !message.trim()) {
      toast.error("Please complete all required fields.");
      return;
    }
    setSubmitted(true);
    toast.success("Your support inquiry has been recorded.");
    setName("");
    setEmail("");
    setMessage("");
  };

  return (
    <div className="max-w-5xl mx-auto px-4 sm:px-6 py-12">
      <div className="grid md:grid-cols-5 gap-8 bg-white border border-slate-200 rounded-2xl shadow-xs p-6 sm:p-10">
        <div className="md:col-span-2 space-y-5 border-b md:border-b-0 md:border-r border-slate-200 pb-6 md:pb-0 md:pr-6">
          <h1 className="text-2xl font-bold text-slate-900">Contact BazaarLink Support</h1>
          <p className="text-sm text-slate-600 leading-relaxed">
            Questions about orders, seller store onboarding, or payment verification? Reach our
            Pakistan marketplace team directly.
          </p>

          <div className="space-y-4 pt-2 text-sm text-slate-700">
            <div className="flex items-center gap-3">
              <FaPhone className="text-[#0F766E] shrink-0" />
              <span>+92 51 9047 000</span>
            </div>
            <div className="flex items-center gap-3">
              <FaEnvelope className="text-[#0F766E] shrink-0" />
              <span>support@bazaarlink.pk</span>
            </div>
            <div className="flex items-center gap-3">
              <FaMapMarkedAlt className="text-[#0F766E] shrink-0" />
              <span>Department of Software Engineering, UET Taxila, Punjab, Pakistan</span>
            </div>
          </div>
        </div>

        <form onSubmit={handleSubmit} className="md:col-span-3 space-y-4">
          {submitted && (
            <div className="p-3 rounded-lg bg-emerald-50 border border-emerald-200 text-emerald-800 text-sm font-medium">
              Thank you! Your message has been received by BazaarLink Support.
            </div>
          )}

          <div>
            <label className="block text-sm font-semibold text-slate-700">Full Name</label>
            <input
              type="text"
              required
              value={name}
              onChange={(e) => setName(e.target.value)}
              placeholder="e.g. Ayesha Khan"
              className="mt-1 block w-full border border-slate-300 rounded-lg px-3 py-2 text-sm focus:outline-hidden focus:ring-2 focus:ring-[#0F766E]"
            />
          </div>

          <div>
            <label className="block text-sm font-semibold text-slate-700">Email Address</label>
            <input
              type="email"
              required
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              placeholder="you@example.pk"
              className="mt-1 block w-full border border-slate-300 rounded-lg px-3 py-2 text-sm focus:outline-hidden focus:ring-2 focus:ring-[#0F766E]"
            />
          </div>

          <div>
            <label className="block text-sm font-semibold text-slate-700">Message</label>
            <textarea
              rows="4"
              required
              value={message}
              onChange={(e) => setMessage(e.target.value)}
              placeholder="Describe your order ID or question..."
              className="mt-1 block w-full border border-slate-300 rounded-lg px-3 py-2 text-sm focus:outline-hidden focus:ring-2 focus:ring-[#0F766E]"
            />
          </div>

          <button
            type="submit"
            className="w-full bg-[#0F766E] hover:bg-[#0D9488] text-white font-semibold py-2.5 rounded-lg transition cursor-pointer"
          >
            Send Message
          </button>
        </form>
      </div>
    </div>
  );
};

export default Contact;
