
import { Component } from '@angular/core';

@Component({
    selector: 'app-footer',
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
