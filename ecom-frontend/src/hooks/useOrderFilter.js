import { useEffect } from "react";
import { useDispatch } from "react-redux";
import { useSearchParams } from "react-router-dom";
import { getOrdersForDashboard } from "../store/actions";

const useOrderFilter = () => {
  const [searchParams] = useSearchParams();
  const dispatch = useDispatch();

  useEffect(() => {
    const params = new URLSearchParams();
    const currentPage = searchParams.get("page") ? Number(searchParams.get("page")) : 1;
    const status = searchParams.get("status");
    const sortBy = searchParams.get("sortBy") || "createdAt";
    const sortOrder = searchParams.get("sortOrder") || "desc";

    params.set("page", String(Math.max(1, currentPage)));
    params.set("pageSize", "20");
    params.set("sortBy", sortBy);
    params.set("sortOrder", sortOrder);
    if (status && status !== "ALL") {
      params.set("status", status);
    }

    dispatch(getOrdersForDashboard(params.toString()));
  }, [dispatch, searchParams]);
};

export default useOrderFilter;
