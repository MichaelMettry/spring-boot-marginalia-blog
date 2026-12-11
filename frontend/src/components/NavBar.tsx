import { useState } from "react";
import {
  Button,
  Chip,
  Dropdown,
  DropdownItem,
  DropdownMenu,
  DropdownTrigger,
  Navbar,
  NavbarBrand,
  NavbarContent,
  NavbarItem,
  NavbarMenu,
  NavbarMenuItem,
  NavbarMenuToggle,
} from "@nextui-org/react";
import { Link, NavLink, useNavigate } from "react-router-dom";
import { useAuth } from "../hooks/useAuth";
import { Logo } from "./Logo";

interface NavEntry {
  to: string;
  label: string;
}

export function NavBar() {
  const { user, isAuthenticated, isEditorial, hasRole, logout } = useAuth();
  const navigate = useNavigate();
  const [menuOpen, setMenuOpen] = useState(false);

  const links: NavEntry[] = [
    { to: "/", label: "Home" },
    { to: "/categories", label: "Categories" },
    { to: "/tags", label: "Tags" },
    ...(isAuthenticated ? [{ to: "/my-posts", label: "My posts" }] : []),
    ...(isEditorial ? [{ to: "/review", label: "Review queue" }] : []),
    ...(hasRole("ADMIN") ? [{ to: "/admin/users", label: "Users" }] : []),
  ];

  const linkClass = ({ isActive }: { isActive: boolean }) =>
    `text-sm transition-colors hover:text-primary ${isActive ? "font-semibold text-primary" : "text-stone-600"}`;

  return (
    <Navbar maxWidth="xl" isBordered isMenuOpen={menuOpen} onMenuOpenChange={setMenuOpen} className="bg-background/80">
      <NavbarContent>
        <NavbarMenuToggle aria-label={menuOpen ? "Close menu" : "Open menu"} className="sm:hidden" />
        <NavbarBrand>
          <Link to="/" className="flex items-center gap-2">
            <Logo />
            <span className="font-serif text-xl font-semibold tracking-tight">Marginalia</span>
          </Link>
        </NavbarBrand>
      </NavbarContent>

      <NavbarContent className="hidden gap-6 sm:flex" justify="center">
        {links.map((link) => (
          <NavbarItem key={link.to}>
            <NavLink to={link.to} end={link.to === "/"} className={linkClass}>
              {link.label}
            </NavLink>
          </NavbarItem>
        ))}
      </NavbarContent>

      <NavbarContent justify="end">
        {isAuthenticated && user ? (
          <>
            <NavbarItem className="hidden sm:flex">
              <Button as={Link} to="/posts/new" color="primary" size="sm">
                Write
              </Button>
            </NavbarItem>
            <NavbarItem>
              <Dropdown placement="bottom-end">
                <DropdownTrigger>
                  <Button variant="light" size="sm" aria-label="Account menu">
                    {user.name}
                    <Chip size="sm" variant="flat" color="secondary">
                      {user.role.toLowerCase()}
                    </Chip>
                  </Button>
                </DropdownTrigger>
                <DropdownMenu
                  aria-label="Account"
                  onAction={(key) => {
                    if (key === "logout") {
                      logout();
                      navigate("/");
                    } else if (key === "my-posts") {
                      navigate("/my-posts");
                    }
                  }}
                >
                  <DropdownItem key="my-posts">My posts</DropdownItem>
                  <DropdownItem key="logout" color="danger" className="text-danger">
                    Sign out
                  </DropdownItem>
                </DropdownMenu>
              </Dropdown>
            </NavbarItem>
          </>
        ) : (
          <>
            <NavbarItem>
              <Link to="/login" className="text-sm text-stone-600 hover:text-primary">
                Sign in
              </Link>
            </NavbarItem>
            <NavbarItem>
              <Button as={Link} to="/register" color="primary" size="sm">
                Join
              </Button>
            </NavbarItem>
          </>
        )}
      </NavbarContent>

      <NavbarMenu>
        {links.map((link) => (
          <NavbarMenuItem key={link.to}>
            <NavLink to={link.to} end={link.to === "/"} className={linkClass} onClick={() => setMenuOpen(false)}>
              {link.label}
            </NavLink>
          </NavbarMenuItem>
        ))}
        {isAuthenticated && (
          <NavbarMenuItem>
            <NavLink to="/posts/new" className={linkClass} onClick={() => setMenuOpen(false)}>
              Write a post
            </NavLink>
          </NavbarMenuItem>
        )}
      </NavbarMenu>
    </Navbar>
  );
}
