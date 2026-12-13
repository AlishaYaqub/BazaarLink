import React from "react";
import { FaShieldAlt, FaStore } from "react-icons/fa";
import { Link } from "react-router-dom";

const Footer = () => {
  return (
    <footer className="mt-16 bg-[#0F2942] text-slate-200 border-t border-slate-800">
      <div className="max-w-7xl mx-auto lg:px-8 sm:px-6 px-4 py-10 grid grid-cols-1 md:grid-cols-3 gap-8">
        <div>
          <div className="flex items-center gap-2 text-lg font-bold text-white">
            <FaStore className="text-teal-400" />
            <span>BazaarLink</span>
          </div>
          <p className="text-sm text-slate-300 mt-2 leading-relaxed">
            Pakistan's Customer-to-Customer (C2C) marketplace connecting individual buyers
            and local sellers with PKR pricing, Cash on Delivery, and sandbox card payments.
          </p>
        </div>

        <div>
          <h3 className="text-sm font-semibold uppercase tracking-wider text-white mb-3">
            Marketplace
          </h3>
          <ul className="space-y-2 text-sm text-slate-300">
            <li><Link to="/products" className="hover:text-teal-300 transition">Browse Products</Link></li>
            <li><Link to="/register" className="hover:text-teal-300 transition">Open a Seller Store</Link></li>
            <li><Link to="/about" className="hover:text-teal-300 transition">About BazaarLink</Link></li>
            <li><Link to="/contact" className="hover:text-teal-300 transition">Contact Support</Link></li>
          </ul>
        </div>

        <div>
          <h3 className="text-sm font-semibold uppercase tracking-wider text-white mb-3">
            Trust & Payments
          </h3>
          <div className="flex items-start gap-2.5 text-sm text-slate-300">
            <FaShieldAlt className="text-teal-400 mt-1 shrink-0" />
            <p className="leading-relaxed">
              Multi-tenant store isolation, server-verified PKR totals, atomic stock reservation,
              and Cash on Delivery (COD) plus clearly labelled Sandbox Card Testing.
            </p>
          </div>
        </div>
      </div>

      <div className="border-t border-slate-800 py-4 text-center text-xs text-slate-400">
        BazaarLink C2C Platform · UET Taxila Software Engineering Project · Currency: PKR
      </div>
    </footer>
  );
};

export default Footer;
