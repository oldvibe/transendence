import { UrlTree } from "@angular/router";

type NavLinkType = 'link' | 'dropdown' | 'button';

export interface NavLink  {
    type: NavLinkType;
    key: string;
    url: UrlTree | string | null;
    icon?: string;
    items?: NavLink[]; // For dropdowns, an array of sub-links
}