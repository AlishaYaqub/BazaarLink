import { Avatar, Menu, MenuItem } from "@mui/material";
import React from "react";
import { BiUser } from "react-icons/bi";
import { FaHandshake, FaShoppingBag, FaUserShield } from "react-icons/fa";
import { IoExitOutline } from "react-icons/io5";
import { useDispatch, useSelector } from "react-redux";
import { Link, useNavigate } from "react-router-dom";
import BackDrop from "./BackDrop";
import { logOutUser } from "../store/actions";
import { getEffectiveRole } from "../utils/role";

const UserMenu = () => {
  const [anchorEl, setAnchorEl] = React.useState(null);
  const open = Boolean(anchorEl);
  const { user } = useSelector((state) => state.auth);
  const dispatch = useDispatch();
  const navigate = useNavigate();

  const effectiveRole = getEffectiveRole(user);
  const isAdmin = effectiveRole === "ADMIN";
  const isSeller = effectiveRole === "SELLER";
  const isCustomer = effectiveRole === "USER";

  const handleClick = (event) => setAnchorEl(event.currentTarget);
  const handleClose = () => setAnchorEl(null);

  const logOutHandler = () => {
    handleClose();
    dispatch(logOutUser(navigate));
  };

  return (
    <div className="relative z-30">
      <button
        type="button"
        onClick={handleClick}
        className="flex items-center gap-2 border border-slate-600 bg-slate-800/70 hover:bg-slate-700 px-2.5 py-1 rounded-full cursor-pointer transition text-white"
      >
        <Avatar
          sx={{ width: 28, height: 28, bgcolor: "#0F766E", fontSize: 13 }}
          alt={user?.username}
        >
          {(user?.username || "U").slice(0, 1).toUpperCase()}
        </Avatar>
        <span className="text-xs font-medium hidden md:inline">{user?.username}</span>
      </button>

      <Menu
        id="user-account-menu"
        anchorEl={anchorEl}
        open={open}
        onClose={handleClose}
        MenuListProps={{ sx: { width: 210 } }}
      >
        <div className="px-4 py-2 border-b border-slate-100">
          <div className="text-xs font-bold text-slate-800 truncate">{user?.fullName || user?.username}</div>
          <div className="text-[11px] text-slate-500 uppercase">
            {isAdmin ? "Administrator" : isSeller ? `Seller (${user?.storeId || "Store"})` : "Customer"}
          </div>
        </div>

        {isCustomer && (
          <Link to="/profile" onClick={handleClose}>
            <MenuItem className="flex gap-2.5 text-sm">
              <BiUser className="text-lg text-slate-700" />
              <span>Profile & Addresses</span>
            </MenuItem>
          </Link>
        )}

        {isCustomer && (
          <Link to="/profile/orders" onClick={handleClose}>
            <MenuItem className="flex gap-2.5 text-sm">
              <FaShoppingBag className="text-base text-slate-700" />
              <span>My Orders</span>
            </MenuItem>
          </Link>
        )}

        {isCustomer && (
          <Link to="/profile/offers" onClick={handleClose}>
            <MenuItem className="flex gap-2.5 text-sm">
              <FaHandshake className="text-base text-slate-700" />
              <span>My Offers</span>
            </MenuItem>
          </Link>
        )}

        {(isAdmin || isSeller) && (
          <Link to={isAdmin ? "/admin" : "/seller"} onClick={handleClose}>
            <MenuItem className="flex gap-2.5 text-sm">
              <FaUserShield className="text-base text-[#0F766E]" />
              <span>{isAdmin ? "Admin Dashboard" : "Seller Dashboard"}</span>
            </MenuItem>
          </Link>
        )}

        <MenuItem onClick={logOutHandler} className="flex gap-2.5 text-sm text-rose-700">
          <IoExitOutline className="text-lg" />
          <span className="font-semibold">Logout</span>
        </MenuItem>
      </Menu>

      {open && <BackDrop />}
    </div>
  );
};

export default UserMenu;
