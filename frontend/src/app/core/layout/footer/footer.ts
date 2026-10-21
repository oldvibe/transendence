
import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';

@Component({
    selector: 'app-footer',
    imports: [RouterLink],
    templateUrl: './footer.html',
    styleUrl: './footer.scss'
})

export class FooterComponent {
    links = [
        { name: 'GitHub', url: 'https://github.com/oldvibe/transendence' },
        { name: 'Privacy Policy', url: '/privacy-policy' },
        { name: 'Terms of Service', url: '/terms-of-service' }
    ]
    copyrightYear = new Date().getFullYear();
    copyrightHolder = 'Transendence';
    
}
