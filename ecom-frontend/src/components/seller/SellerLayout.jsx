import React, { useState } from "react";
import { Outlet } from "react-router-dom";
import { Dialog, DialogBackdrop, DialogPanel } from "@headlessui/react";
import { RxCross1 } from "react-icons/rx";
import { FaBars } from "react-icons/fa";
import Sidebar from "../shared/Sidebar";

const SellerLayout = () => {
  const [sidebarOpen, setSidebarOpen] = useState(false);

  return (
    <div className="min-h-[calc(100vh-70px)] bg-slate-50 flex">
      <Dialog open={sidebarOpen} onClose={() => setSidebarOpen(false)} className="relative z-50 lg:hidden">
        <DialogBackdrop className="fixed inset-0 bg-slate-900/60" />
        <div className="fixed inset-0 flex">
          <DialogPanel className="relative flex w-64 flex-1 bg-[#0F2942]">
            <button
              type="button"
              onClick={() => setSidebarOpen(false)}
              className="absolute right-3 top-4 text-white p-1"
            >
              <RxCross1 className="text-xl" />
            </button>
            <Sidebar onNavigate={() => setSidebarOpen(false)} />
          </DialogPanel>
        </div>
      </Dialog>

      <aside className="hidden lg:block shrink-0">
        <Sidebar />
      </aside>

      <div className="flex-1 min-w-0">
        <div className="flex items-center gap-3 px-4 py-3 bg-white border-b border-slate-200 lg:hidden">
          <button type="button" onClick={() => setSidebarOpen(true)} className="text-slate-700 p-1">
            <FaBars className="text-xl" />
          </button>
          <span className="text-sm font-bold text-slate-800">Seller Portal</span>
        </div>

        <main className="p-4 sm:p-6 lg:p-8 max-w-7xl mx-auto">
          <Outlet />
        </main>
      </div>
    </div>
  );
};

export default SellerLayout;
