import React from "react";
import { FaTachometerAlt } from "react-icons/fa";
import { useSelector } from "react-redux";
import { Link, useLocation } from "react-router-dom";
import { adminNavigation, sellerNavigation } from "../../utils";
import { getEffectiveRole } from "../../utils/role";
import classNames from "classnames";

const Sidebar = ({ onNavigate }) => {
  const pathName = useLocation().pathname;
  const { user } = useSelector((state) => state.auth);
  const isAdmin = getEffectiveRole(user) === "ADMIN";
  const sideBarLayout = isAdmin ? adminNavigation : sellerNavigation;

  return (
    <div className="flex flex-col h-full w-64 bg-[#0F2942] text-white border-r border-slate-800 px-4 py-6">
      <div className="flex items-center gap-3 mb-7 px-2">
        <div className="p-2 bg-[#0F766E] rounded-lg">
          <FaTachometerAlt className="text-white text-lg" />
        </div>
        <div>
          <div className="text-sm font-bold tracking-wide">
            {isAdmin ? "Admin Console" : "Seller Portal"}
          </div>
          <div className="text-[11px] text-teal-300 truncate max-w-[160px]">
            {isAdmin ? "Platform Oversight" : user?.storeName || user?.storeId || "My Store"}
          </div>
        </div>
      </div>

      <nav className="flex-1 overflow-y-auto">
        <ul className="space-y-1.5">
          {sideBarLayout.map((item) => {
            const isActive = pathName === item.href;
            return (
              <li key={item.name}>
                <Link
                  to={item.href}
                  onClick={onNavigate}
                  className={classNames(
                    "flex items-center gap-3 px-3.5 py-2.5 rounded-lg text-sm font-medium transition",
                    isActive
                      ? "bg-[#0F766E] text-white shadow-xs"
                      : "text-slate-300 hover:text-white hover:bg-white/10"
                  )}
                >
                  <item.icon className="text-base shrink-0" />
                  <span>{item.name}</span>
                </Link>
              </li>
            );
          })}
        </ul>
      </nav>

      <div className="pt-4 border-t border-slate-700/70 text-[11px] text-slate-400 px-2">
        BazaarLink Pakistan · PKR
      </div>
    </div>
  );
};

export default Sidebar;
