import React, { useEffect } from "react";
import DashboardOverview from "./DashboardOverview";
import { FaBoxOpen, FaCheckCircle, FaClock, FaCoins, FaShoppingCart, FaStore, FaUsers } from "react-icons/fa";
import { useDispatch, useSelector } from "react-redux";
import { analyticsAction } from "../../../store/actions";
import Loader from "../../shared/Loader";
import ErrorPage from "../../shared/ErrorPage";

const Dashboard = () => {
  const dispatch = useDispatch();
  const { isLoading, errorMessage } = useSelector((state) => state.errors);
  const { analytics } = useSelector((state) => state.admin);

  useEffect(() => {
    dispatch(analyticsAction());
  }, [dispatch]);

  if (isLoading) return <Loader />;
  if (errorMessage) return <ErrorPage message={errorMessage} />;

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold text-slate-900">Platform Overview</h1>
        <p className="text-xs text-slate-500 mt-1">
          Live BazaarLink Pakistan marketplace metrics (PKR)
        </p>
      </div>

      <div className="grid gap-4 xl:grid-cols-4 md:grid-cols-2 grid-cols-1">
        <DashboardOverview title="Total Users" amount={analytics?.totalUsers} Icon={FaUsers} />
        <DashboardOverview title="Seller Stores" amount={analytics?.totalSellers} Icon={FaStore} />
        <DashboardOverview title="Active & Listed Items" amount={analytics?.productCount} Icon={FaBoxOpen} />
        <DashboardOverview title="Total Orders" amount={analytics?.totalOrders} Icon={FaShoppingCart} />
        <DashboardOverview title="Completed Orders" amount={analytics?.completedOrders} Icon={FaCheckCircle} />
        <DashboardOverview title="Pending Card Payments" amount={analytics?.pendingPayments} Icon={FaClock} />
        <DashboardOverview title="Placed / Completed Revenue" amount={analytics?.totalRevenue} Icon={FaCoins} revenue />
      </div>
    </div>
  );
};

export default Dashboard;
