import React, { useEffect, useState } from "react";
import { FaBoxOpen, FaCoins, FaHandshake, FaShoppingCart } from "react-icons/fa";
import { useDispatch, useSelector } from "react-redux";
import DashboardOverview from "../../admin/dashboard/DashboardOverview";
import { dashboardProductsAction, getOrdersForDashboard } from "../../../store/actions";
import api from "../../../api/api";
import Loader from "../../shared/Loader";
import ErrorPage from "../../shared/ErrorPage";

const SellerDashboard = () => {
  const dispatch = useDispatch();
  const { user } = useSelector((state) => state.auth);
  const { isLoading, errorMessage } = useSelector((state) => state.errors);
  const { products, pagination: productPagination } = useSelector((state) => state.products);
  const { adminOrder, pagination: orderPagination } = useSelector((state) => state.order || {});
  const [offerCount, setOfferCount] = useState(0);

  useEffect(() => {
    dispatch(dashboardProductsAction("pageNumber=0&pageSize=12", false));
    dispatch(getOrdersForDashboard("page=1&pageSize=20&sortBy=createdAt&sortOrder=desc"));
    api
      .get("/v1/offers/seller")
      .then((res) => setOfferCount((res.data?.data || []).filter((o) => o.status === "PENDING").length))
      .catch(() => {});
  }, [dispatch]);

  if (isLoading) return <Loader />;
  if (errorMessage) return <ErrorPage message={errorMessage} />;

  const productCount = productPagination?.totalElements ?? products?.length ?? 0;
  const orderCount = orderPagination?.totalElements ?? adminOrder?.length ?? 0;
  const sellerRevenue = (adminOrder || [])
    .filter((o) => o.status !== "CANCELLED")
    .reduce((sum, o) => sum + Number(o?.sellerSubtotal || 0), 0);

  return (
    <div className="space-y-6">
      <div className="bg-white border border-slate-200 rounded-xl p-6 shadow-xs flex flex-wrap items-center justify-between gap-4">
        <div>
          <span className="text-xs font-mono font-bold text-[#0F766E]">
            STORE ID: {user?.storeId || "N/A"}
          </span>
          <h1 className="text-2xl font-bold text-slate-900 mt-1">
            {user?.storeName || "Seller Dashboard"}
          </h1>
          <p className="text-xs text-slate-500 mt-0.5">
            Own-store analytics and fulfilment — strictly isolated from other stores
          </p>
        </div>
      </div>

      <div className="grid md:grid-cols-2 xl:grid-cols-4 grid-cols-1 gap-4">
        <DashboardOverview title="My Listings" amount={productCount} Icon={FaBoxOpen} />
        <DashboardOverview title="Visible Store Orders" amount={orderCount} Icon={FaShoppingCart} />
        <DashboardOverview title="Own-Store Revenue" amount={sellerRevenue} Icon={FaCoins} revenue />
        <DashboardOverview title="Pending Offers" amount={offerCount} Icon={FaHandshake} />
      </div>
    </div>
  );
};

export default SellerDashboard;
