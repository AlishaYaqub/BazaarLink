import React from "react";
import { formatRevenue } from "../../../utils/formatPrice";

const DashboardOverview = ({ title, amount, Icon, revenue = false }) => {
  const displayValue = revenue ? formatRevenue(amount) : amount ?? 0;

  return (
    <div className="bg-white border border-slate-200 rounded-xl p-5 shadow-xs flex items-center justify-between">
      <div>
        <div className="text-xs font-semibold uppercase tracking-wider text-slate-500">
          {title}
        </div>
        <div className="text-2xl font-extrabold text-slate-900 mt-1">{displayValue}</div>
      </div>
      {Icon && (
        <div className="w-11 h-11 rounded-lg bg-teal-50 text-[#0F766E] flex items-center justify-center">
          <Icon className="text-xl" />
        </div>
      )}
    </div>
  );
};

export default DashboardOverview;
