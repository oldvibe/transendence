import { Component } from '@angular/core';

@Component({
    selector: 'app-community',
    templateUrl: './community.html',
    styleUrl: './community.scss',
})

export class Community {
    communityName: string = '';
    communityDescription: string = '';
}