import { useEffect } from "react";
import { useDispatch, useSelector } from "react-redux";
import { useSearchParams } from "react-router-dom";
import { dashboardProductsAction, fetchProducts } from "../store/actions";
import { getEffectiveRole } from "../utils/role";

const useProductFilter = () => {
  const [searchParams] = useSearchParams();
  const dispatch = useDispatch();

  useEffect(() => {
    const params = new URLSearchParams();
    const currentPage = searchParams.get("page") ? Number(searchParams.get("page")) : 1;
    params.set("pageNumber", Math.max(0, currentPage - 1));
    params.set("pageSize", "12");

    const sortBy = searchParams.get("sortBy") || "createdAt";
    const sortOrder = searchParams.get("sortby") || "desc";
    const categoryParams = searchParams.get("category");
    const keyword = searchParams.get("keyword");
    const condition = searchParams.get("condition");
    const minPrice = searchParams.get("minPrice");
    const maxPrice = searchParams.get("maxPrice");

    params.set("sortBy", sortBy);
    params.set("sortOrder", sortOrder);

    if (categoryParams && categoryParams !== "all") params.set("category", categoryParams);
    if (keyword) params.set("keyword", keyword);
    if (condition && condition !== "all") params.set("condition", condition);
    if (minPrice) params.set("minPrice", minPrice);
    if (maxPrice) params.set("maxPrice", maxPrice);

    dispatch(fetchProducts(params.toString()));
  }, [dispatch, searchParams]);
};

export const useDashboardProductFilter = () => {
  const { user } = useSelector((state) => state.auth);
  const isAdmin = getEffectiveRole(user) === "ADMIN";
  const [searchParams] = useSearchParams();
  const dispatch = useDispatch();

  useEffect(() => {
    const params = new URLSearchParams();
    const currentPage = searchParams.get("page") ? Number(searchParams.get("page")) : 1;
    params.set("pageNumber", Math.max(0, currentPage - 1));
    params.set("pageSize", "12");
    dispatch(dashboardProductsAction(params.toString(), isAdmin));
  }, [dispatch, searchParams, isAdmin]);
};

export default useProductFilter;
