import React, { useEffect } from "react";
import { NavLink, Outlet } from "react-router-dom";
import { useDispatch } from "react-redux";
import { getUserAddresses } from "../../store/actions";

const ProfileLayout = () => {
  const dispatch = useDispatch();

  useEffect(() => {
    dispatch(getUserAddresses());
  }, [dispatch]);

  const tabClass = ({ isActive }) =>
    `px-4 py-2 rounded-lg text-sm font-semibold transition ${
      isActive
        ? "bg-[#0F2942] text-white"
        : "bg-white text-slate-700 border border-slate-200 hover:bg-slate-100"
    }`;

  return (
    <div className="max-w-6xl mx-auto lg:px-8 sm:px-6 px-4 py-8 space-y-6">
      <div className="flex flex-wrap gap-2">
        <NavLink to="/profile" end className={tabClass}>
          Profile & Addresses
        </NavLink>
        <NavLink to="/profile/orders" className={tabClass}>
          My Orders
        </NavLink>
        <NavLink to="/profile/offers" className={tabClass}>
          My C2C Offers
        </NavLink>
      </div>
      <Outlet />
    </div>
  );
};

export default ProfileLayout;
