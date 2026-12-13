import React from "react";
import { FaHandshake, FaLock, FaMoneyBillWave, FaStore } from "react-icons/fa";
import { Link } from "react-router-dom";

const About = () => {
  return (
    <div className="max-w-5xl mx-auto px-4 sm:px-6 py-12 space-y-10">
      <div className="bg-white border border-slate-200 rounded-2xl p-8 shadow-xs">
        <span className="text-xs font-bold uppercase tracking-wider text-[#0F766E]">
          About BazaarLink
        </span>
        <h1 className="text-3xl sm:text-4xl font-extrabold text-slate-900 mt-2">
          Pakistan's Customer-to-Customer (C2C) Marketplace
        </h1>
        <p className="text-slate-600 mt-4 leading-relaxed">
          BazaarLink connects individual sellers across Pakistan directly with buyers in a single
          multi-tenant marketplace. Every seller manages their own store inventory, prices in PKR,
          and item fulfilment steps independently, while buyers enjoy transparent pricing, optional
          C2C offer negotiation, Cash on Delivery, and sandbox-verified card payments.
        </p>
        <div className="mt-6 flex flex-wrap gap-3">
          <Link
            to="/products"
            className="bg-[#0F766E] hover:bg-[#0D9488] text-white font-semibold px-5 py-2.5 rounded-lg text-sm transition"
          >
            Explore Listings
          </Link>
          <Link
            to="/register"
            className="border border-slate-300 text-slate-800 hover:bg-slate-100 font-semibold px-5 py-2.5 rounded-lg text-sm transition"
          >
            Create Buyer or Seller Account
          </Link>
        </div>
      </div>

      <div className="grid sm:grid-cols-2 gap-6">
        <div className="bg-white border border-slate-200 rounded-xl p-6 shadow-xs">
          <FaStore className="text-2xl text-[#0F766E] mb-3" />
          <h2 className="text-lg font-bold text-slate-900">Strict Multi-Tenant Store Isolation</h2>
          <p className="text-sm text-slate-600 mt-2">
            Sellers only view and fulfil their own store items. Customer emails, payment records,
            and competing stores' items are never exposed to other sellers.
          </p>
        </div>

        <div className="bg-white border border-slate-200 rounded-xl p-6 shadow-xs">
          <FaHandshake className="text-2xl text-[#0F766E] mb-3" />
          <h2 className="text-lg font-bold text-slate-900">Direct C2C Offer & Acceptance</h2>
          <p className="text-sm text-slate-600 mt-2">
            Buyers can submit price offers on listings, sellers can accept or counter, and accepted
            offers flow cleanly into checkout at the agreed PKR price.
          </p>
        </div>

        <div className="bg-white border border-slate-200 rounded-xl p-6 shadow-xs">
          <FaMoneyBillWave className="text-2xl text-[#0F766E] mb-3" />
          <h2 className="text-lg font-bold text-slate-900">Pakistani PKR & COD Support</h2>
          <p className="text-sm text-slate-600 mt-2">
            All amounts are calculated server-side in PKR with two-decimal precision. Cash on
            Delivery works independently, alongside a clearly labelled Sandbox Card Gateway.
          </p>
        </div>

        <div className="bg-white border border-slate-200 rounded-xl p-6 shadow-xs">
          <FaLock className="text-2xl text-[#0F766E] mb-3" />
          <h2 className="text-lg font-bold text-slate-900">Atomic Stock & Idempotent Orders</h2>
          <p className="text-sm text-slate-600 mt-2">
            Inventory is reserved atomically at checkout with Idempotency-Key protection so retries
            never create duplicate orders and cancellations automatically restore stock.
          </p>
        </div>
      </div>
    </div>
  );
};

export default About;
