import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';

@Component({
  selector: 'app-not-found',
  imports: [RouterLink],
  templateUrl: './not-found.html',
  styleUrl: './not-found.scss',
})

export class NotFound {

  message = 'Oops! The page you are looking for does not exist. It might have been moved or deleted.';
}
