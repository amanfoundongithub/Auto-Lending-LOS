import { Component, input } from '@angular/core';
import { FormGroup, ReactiveFormsModule } from '@angular/forms';
import { VehicleCondition } from '../../../../../../../shared/models/application.model';

@Component({
  selector: 'app-vehicle-step',
  standalone: true,
  imports: [ReactiveFormsModule],
  templateUrl: './vehicle-step.component.html',
  styleUrl: './vehicle-step.component.scss',
})
export class VehicleStepComponent {

  readonly vehicleGroup = input.required<FormGroup>();

  readonly vehicleConditions: VehicleCondition[] = [
    'NEW',
    'USED',
    'CERTIFIED_PRE_OWNED',
  ];
}
