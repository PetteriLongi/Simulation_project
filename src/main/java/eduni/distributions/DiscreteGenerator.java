package eduni.distributions;

import eduni.distributions.Seedable;


public interface DiscreteGenerator extends Seedable {
    long sample(); 
}



