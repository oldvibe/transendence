import { Component, DestroyRef, inject, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { TranslocoDirective } from '@jsverse/transloco';

@Component({ selector: 'app-global-chat', imports: [FormsModule, TranslocoDirective], templateUrl: './global-chat.html', styleUrl: '../../pages/community/community.scss' })
export class GlobalChat {}