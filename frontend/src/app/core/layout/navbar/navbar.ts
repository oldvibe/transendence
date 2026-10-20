import { Component } from "@angular/core";


@Component( {
    selector: "app-navbar",
    templateUrl: "./navbar.html",
    styleUrl: "./navbar.scss"
})

export class NavbarComponent {
    isCollapsed = true;
    links = [
        { name: "Home", url: "/" },
        { name: "Profile", url: "/profile" },
        { name: "Game", url: "/game" },
        { name: "Chat", url: "/chat" }];
    
}