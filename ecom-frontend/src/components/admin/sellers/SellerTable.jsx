import React from "react";
import { useLocation, useNavigate, useSearchParams } from "react-router-dom";
import { DataGrid } from "@mui/x-data-grid";
import { sellerTableColumns } from "../../helper/tableColumn";

const SellerTable = ({ sellers, pagination }) => {
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const pathname = useLocation().pathname;
  const currentPage = (pagination?.pageNumber ?? 0) + 1;

  const tableRecords = (sellers || []).map((item) => ({
    id: item.userId,
    publicId: item.publicId,
    storeId: item.storeId || "-",
    storeName: item.storeName || "-",
    storeCity: item.storeCity || "Pakistan",
    username: item.username,
    fullName: item.fullName,
    email: item.email,
    phone: item.phone,
    active: item.active,
  }));

  const handlePaginationChange = (paginationModel) => {
    const page = paginationModel.page + 1;
    const params = new URLSearchParams(searchParams);
    params.set("page", page.toString());
    navigate(`${pathname}?${params.toString()}`);
  };

  return (
    <div className="bg-white rounded-xl border border-slate-200 p-4 shadow-xs w-full overflow-x-auto">
      <DataGrid
        className="w-full"
        rows={tableRecords}
        paginationMode="server"
        rowCount={pagination?.totalElements || 0}
        columns={sellerTableColumns}
        paginationModel={{
          pageSize: pagination?.pageSize || 10,
          page: Math.max(0, currentPage - 1),
        }}
        onPaginationModelChange={handlePaginationChange}
        disableRowSelectionOnClick
        disableColumnResize
        autoHeight
        pageSizeOptions={[pagination?.pageSize || 10]}
      />
    </div>
  );
};

export default SellerTable;
