import { Component, Injectable, inject, input, signal } from '@angular/core';
import { bootstrapApplication } from '@angular/platform-browser';
import { HttpClient, provideHttpClient } from '@angular/common/http';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink, RouterOutlet, provideRouter, withHashLocation, withComponentInputBinding } from '@angular/router';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { DestroyRef } from '@angular/core';
import { tools, LIMIT, loan, endpoint, failure, type Loan, type Receipt } from '../shared/model';

@Injectable({ providedIn: 'root' })
class LoanApi {
  private http = inject(HttpClient);

  send(body: Loan, fail: boolean) {
    return this.http.post<Receipt>(endpoint, body, {
      headers: { 'X-Demo-Fail': String(fail) }
    });
  }
}

@Component({
  standalone: true, imports: [RouterLink],
  template: `
    <h1>Tool catalogue</h1>
    <p>Choose a tool to request a loan.</p>
    @for (tool of tools; track tool.id) {
      <a class="item" [routerLink]="['/tools', tool.id]">
        <span [class]="'icon ' + tool.id"></span>
        <span><strong>{{ tool.name }}</strong><small>{{ tool.spec }}</small></span>
      </a>
    }
  `
})
class Catalogue { tools = tools; }

@Component({
  selector: 'loan-form', standalone: true,
  imports: [RouterLink, ReactiveFormsModule],
  templateUrl: './request.html'
})
class RequestForm {
  tool = input.required<typeof tools[number]>();
  private api = inject(LoanApi);
  private destroy = inject(DestroyRef);
  limit = LIMIT;
  failure = failure;
  attempted = false;
  pending = signal(false);
  failed = signal(false);
  receipt = signal<Receipt | null>(null);
  form = new FormGroup({
    borrower: new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.pattern(/\S/)] }),
    pickupNote: new FormControl('', { nonNullable: true, validators: Validators.maxLength(LIMIT) }),
    simulate: new FormControl(false, { nonNullable: true })
  });
  fields = this.form.controls;

  submit() {
    if (this.pending()) return;
    this.attempted = true;
    this.failed.set(false);
    if (this.form.invalid) return;
    const { borrower, pickupNote, simulate } = this.form.getRawValue();
    const body = loan(this.tool().id, borrower, pickupNote);
    this.pending.set(true);
    this.api.send(body, simulate).pipe(takeUntilDestroyed(this.destroy)).subscribe({
      next: result => { this.pending.set(false); this.receipt.set(result); },
      error: () => { this.pending.set(false); this.failed.set(true); }
    });
  }
}

@Component({
  standalone: true, imports: [RequestForm, RouterLink],
  template: `
    @for (tool of selected(); track tool.id) {
      <loan-form [tool]="tool" />
    } @empty {
      <h1>Unknown tool</h1><a routerLink="/">Catalogue</a>
    }
  `
})
class Detail {
  id = input.required<string>();
  selected() { return tools.filter(tool => tool.id === this.id()); }
}

@Component({ selector: 'tool-app', standalone: true, imports: [RouterOutlet],
  template: '<router-outlet />' })
class App {}

bootstrapApplication(App, {
  providers: [
    provideHttpClient(),
    provideRouter([
      { path: '', component: Catalogue },
      { path: 'tools/:id', component: Detail },
      { path: '**', redirectTo: '' }
    ], withHashLocation(), withComponentInputBinding())
  ]
});
